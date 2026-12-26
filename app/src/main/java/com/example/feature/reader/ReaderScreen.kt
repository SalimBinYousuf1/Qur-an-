package com.example.feature.reader

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.view.WindowManager
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import com.example.ui.components.tactile3DPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import com.example.ui.components.MushafPremiumIcons
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import coil.size.Precision
import com.example.AppContainer
import com.example.R
import com.example.audio.NarrationAudioPlayer
import com.example.data.download.DownloadRepository
import com.example.data.prefs.ArabicScript
import com.example.data.prefs.ReadingMode
import com.example.data.quran.AyahBoxEntity
import com.example.data.quran.AyahEntity
import com.example.data.quran.AyahWithTranslation
import com.example.data.quran.HdPageManager
import com.example.data.quran.IndoPakPageCatalog
import com.example.data.quran.SurahEntity
import com.example.domain.model.formatNumber
import com.example.domain.usecase.ArabicDiacriticsHelper
import com.example.domain.usecase.ArabicNormalizer
import com.example.ui.components.CircleIconButton
import com.example.ui.components.QuranPrimaryButton
import com.example.ui.components.QuranSnackbarHost
import com.example.ui.components.appBackdropBrush
import com.example.ui.components.neumorphicBevelBorder
import com.example.ui.components.neumorphicExtruded
import com.example.ui.components.neumorphicFaceBrush
import com.example.ui.components.quranOuterShadow
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalArabicScript
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.NightOverlayColor
import com.example.ui.theme.PaperLight
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import com.example.ui.theme.ReaderNightNeutral
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Pure progressive double-tap zoom stepper:
 * 1.0f -> 1.75f -> 2.65f -> 4.0f (max) -> back to 1.0f (fit position).
 */
internal fun nextProgressiveDoubleTapScale(currentScale: Float): Float = when {
    currentScale >= 3.85f -> 1.0f
    currentScale < 1.55f -> 1.75f
    currentScale < 2.45f -> 2.65f
    else -> 4.0f
}

internal const val DOUBLE_TAP_ZOOM_STEP = 0.20f
internal const val DOUBLE_TAP_MAX_ZOOM = 1.60f

/**
 * Step-by-step double-tap zoom:
 * Cycles cleanly up to 160% then resets (100% -> 120% -> 140% -> 160% -> 100%).
 */
internal fun nextStepUpThenResetZoom(
    currentScale: Float,
    step: Float = DOUBLE_TAP_ZOOM_STEP,
    maxScale: Float = DOUBLE_TAP_MAX_ZOOM
): Float {
    if (currentScale >= maxScale - 0.01f) return 1.0f
    val currentStepIndex = kotlin.math.floor(((currentScale - 1.0f) / step) + 0.01f).toInt().coerceAtLeast(0)
    val next = 1.0f + (currentStepIndex + 1) * step
    val rounded = kotlin.math.round(next * 100f) / 100f
    return rounded.coerceAtMost(maxScale)
}

/**
 * Bidirectional double-tap zoom cycle:
 * 100% -> 120% -> 140% -> 160% -> 140% -> 120% -> 100%.
 * Works cleanly from any intermediate pinch-zoomed or 100% scale.
 */
internal fun nextBidirectionalDoubleTapStep(
    currentScale: Float,
    zoomingOut: Boolean
): Pair<Float, Boolean> {
    val eps = 0.01f
    val step = DOUBLE_TAP_ZOOM_STEP
    val maxScale = DOUBLE_TAP_MAX_ZOOM
    return when {
        currentScale <= 1.0f + eps -> 1.20f to false
        currentScale >= maxScale - eps -> 1.40f to true
        zoomingOut -> {
            val prevIdx = (kotlin.math.ceil(((currentScale - 1.0f) / step) - eps).toInt() - 1)
                .coerceAtLeast(0)
            val target = kotlin.math.round((1.0f + prevIdx * step) * 100f) / 100f
            target to (target > 1.0f + eps)
        }
        else -> {
            val nextIdx = kotlin.math.floor(((currentScale - 1.0f) / step) + eps).toInt() + 1
            val target = (kotlin.math.round((1.0f + nextIdx * step) * 100f) / 100f)
                .coerceAtMost(maxScale)
            target to (target >= maxScale - eps)
        }
    }
}

@Composable
fun ReaderScreen(
    container: AppContainer,
    surahId: Int,
    ayahNumber: Int,
    page: Int,
    modeOverride: ReadingMode?,
    highlightLanding: Boolean = false,
    onBack: () -> Unit,
    onOpenSearchForSurah: (Int) -> Unit,
    onOpenAudio: (Int) -> Unit,
    onOpenTranslation: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val viewModel: ReaderViewModel = viewModel(
        factory = ReaderViewModel.Factory(container, surahId, ayahNumber, page, modeOverride, highlightLanding)
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val audioState by container.audioController.state.collectAsStateWithLifecycle()
    val colors = LocalQuranColors.current
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val configuration = LocalConfiguration.current
    val isLandscapeNow = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    var requestedLandscape by rememberSaveable { mutableStateOf(false) }
    var pageDialOpen by remember { mutableStateOf(false) }
    var zoomedPage by remember { mutableStateOf<Int?>(null) }
    val narrationPlayer = remember(context) { NarrationAudioPlayer(context.applicationContext) }
    val narrationState by narrationPlayer.state.collectAsStateWithLifecycle()

    LaunchedEffect(narrationState.error) {
        val err = narrationState.error ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(err)
        narrationPlayer.clearError()
    }

    DisposableEffect(narrationPlayer) {
        onDispose { narrationPlayer.release() }
    }

    LaunchedEffect(narrationState.error) {
        val err = narrationState.error
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
        }
    }

    LaunchedEffect(state.currentPage, state.settings.twoPageLandscape, state.settings.arabicScript) {
        zoomedPage = null
    }

    LaunchedEffect(state.barsVisible, state.isFocusLocked, state.settings.readingMode) {
        if ((!state.barsVisible && !state.isFocusLocked) || state.settings.readingMode != ReadingMode.MUSHAF) {
            pageDialOpen = false
        }
    }

    // Keep screen on while reader is open if setting is enabled (Section 6)
    DisposableEffect(state.settings.keepScreenOn, activity) {
        if (state.settings.keepScreenOn) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Orientation lock management (Section 8.5)
    DisposableEffect(activity) {
        onDispose {
            runCatching {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    val bookmarkAddedMsg = stringResource(R.string.bookmark_added)
    val bookmarkRemovedMsg = stringResource(R.string.bookmark_removed)
    val undoLabel = stringResource(R.string.action_undo)
    val tafsirMissingMsg = stringResource(R.string.tafsir_missing_msg)
    val downloadingAudioMsg = stringResource(R.string.downloading_active_title)
    val copiedMsg = stringResource(R.string.copied_to_clipboard)

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ReaderEvent.BookmarkToggled -> {
                    val res = snackbarHostState.showSnackbar(
                        message = if (event.added) bookmarkAddedMsg else bookmarkRemovedMsg,
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Short
                    )
                    if (res == SnackbarResult.ActionPerformed) {
                        viewModel.undoBookmarkToggle(event)
                    }
                }
                ReaderEvent.ShowTafsirMissing -> {
                    snackbarHostState.showSnackbar(tafsirMissingMsg)
                }
                ReaderEvent.AudioDownloadingInProgress -> {
                    snackbarHostState.showSnackbar(downloadingAudioMsg)
                }
            }
        }
    }

    val isNight = state.settings.nightMode
    val readerBg = if (isNight) ReaderNightNeutral else colors.background
    val barBg = if (isNight) ReaderNightNeutral else colors.surface
    val barText = if (isNight) Color.White else colors.textPrimary
    val barSubText = if (isNight) Color(0xFF9EA6B8) else colors.textSecondary
    val barDivider = if (isNight) Color(0xFF2E3543) else colors.divider
    val isArabic = state.settings.language == "ar"
    val activeScript = state.settings.arabicScript
    val activeHighlightGlobal = when {
        state.landedAyahGlobalIndex != null -> state.landedAyahGlobalIndex
        audioState.isActive -> audioState.currentAyahGlobalIndex
        else -> state.selectedAyah?.ayah?.globalIndex
    }
    val hdVersion by container.hdPageManager.cachedVersion.collectAsStateWithLifecycle()

    var spreadZoomed by remember { mutableStateOf(false) }
    var currentMushafZoom by remember(state.currentPage, activeScript) { mutableFloatStateOf(1f) }
    var crownZoomCommand by remember { mutableStateOf<Pair<Int, Float>?>(null) }
    var crownCommandSeq by remember { mutableStateOf(0) }
    LaunchedEffect(state.currentPage, activeScript) {
        crownZoomCommand = null
    }
    val isAnyZoomed = state.settings.readingMode == ReadingMode.MUSHAF && (zoomedPage != null || spreadZoomed)

    Scaffold(
        containerColor = if (isNight) ReaderNightNeutral else Color.Transparent,
        snackbarHost = { QuranSnackbarHost(snackbarHostState) },
        modifier = Modifier
            .fillMaxSize()
            .then(if (isNight) Modifier else Modifier.background(appBackdropBrush()))
            .testTag("reader_screen")
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            // Main Reading Content (wait for persisted DataStore settings so only the user's selected Mushaf ever loads)
            if (!state.isSettingsLoaded) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(readerBg),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = colors.primary,
                        strokeWidth = 2.5.dp
                    )
                }
            } else if (state.settings.readingMode == ReadingMode.MUSHAF) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = { viewModel.toggleBars() })
                        }
                        .then(
                            if (isAnyZoomed) {
                                Modifier
                            } else {
                                Modifier
                                    .statusBarsPadding()
                                    .navigationBarsPadding()
                                    .padding(
                                        start = 6.dp,
                                        end = 6.dp,
                                        top = if (state.barsVisible) 58.dp else 4.dp,
                                        bottom = if (state.barsVisible) 118.dp else 46.dp
                                    )
                            }
                        )
                ) {
                    val isWideViewport = maxWidth > maxHeight
                    val isLandscapeTwoPage = state.settings.twoPageLandscape && isWideViewport
                    val totalPages = state.totalPages.coerceAtLeast(1)

                    if (isLandscapeTwoPage) {
                        LandscapeOpenBookSpread(
                            currentPage = state.currentPage,
                            totalPages = totalPages,
                            script = activeScript,
                            isNight = isNight,
                            isAnyZoomed = isAnyZoomed,
                            zoomedPage = zoomedPage,
                            hdPageManager = container.hdPageManager,
                            onPageSelected = { selectedPage ->
                                if (selectedPage in 1..totalPages) {
                                    viewModel.onPageSelected(selectedPage)
                                }
                            },
                            onSpreadZoomChanged = { zoomed -> spreadZoomed = zoomed },
                            externalZoomCommand = crownZoomCommand,
                            onSpreadZoomScaleChanged = { s -> currentMushafZoom = s },
                            onZoomStarted = { viewModel.hideBars() },
                            onToggleBars = { viewModel.toggleBars() },
                            modifier = Modifier.fillMaxSize()
                        ) { pg, pageIsZoomedMode, pageMod ->
                            val pgBoxes = when (pg) {
                                state.currentPage -> state.pageBoxes
                                state.companionPage -> state.companionPageBoxes
                                else -> emptyList()
                            }
                            val pgAyahs = when (pg) {
                                state.currentPage -> state.pageAyahs
                                state.companionPage -> state.companionPageAyahs
                                else -> emptyList()
                            }
                            val pgScripts = when (pg) {
                                state.currentPage -> state.pageScriptTexts
                                state.companionPage -> state.companionScriptTexts
                                else -> emptyMap()
                            }
                            key(pg) {
                                MushafPageCard(
                                    page = pg,
                                    script = activeScript,
                                    boxes = pgBoxes,
                                    allSurahs = state.allSurahs,
                                    initialAyahs = pgAyahs,
                                    initialScriptTexts = pgScripts,
                                    onLoadScriptPage = { p, s -> viewModel.loadScriptPageData(p, s) },
                                    highlightedAyahGlobal = null,
                                    isLandingHighlight = false,
                                    isNight = isNight,
                                    isArabicUi = isArabic,
                                    hdPageManager = container.hdPageManager,
                                    onToggleBars = { viewModel.toggleBars() },
                                    onTapPageNormalized = { _, _ -> viewModel.toggleBars() },
                                    onLongPressNormalized = { nx, ny ->
                                        viewModel.selectAyahByTapOnPage(pg, nx, ny)
                                    },
                                    onSelectAyah = { viewModel.selectAyah(it) },
                                    onZoomStateChanged = { zoomed ->
                                        if (zoomed) zoomedPage = pg
                                        else if (zoomedPage == pg) zoomedPage = null
                                    },
                                    inBookSpread = !pageIsZoomedMode,
                                    modifier = pageMod
                                )
                            }
                        }
                    } else {
                        key(activeScript, totalPages) {
                            val singlePagerState = rememberPagerState(
                                initialPage = (state.currentPage - 1).coerceIn(0, totalPages - 1),
                                pageCount = { totalPages }
                            )
                            LaunchedEffect(state.currentPage, totalPages) {
                                val targetIdx = (state.currentPage - 1).coerceIn(0, totalPages - 1)
                                if (singlePagerState.currentPage != targetIdx && !singlePagerState.isScrollInProgress) {
                                    singlePagerState.scrollToPage(targetIdx)
                                }
                            }
                            LaunchedEffect(singlePagerState, totalPages) {
                                snapshotFlow { singlePagerState.settledPage }.collect { idx ->
                                    val committedPage = (idx + 1).coerceIn(1, totalPages)
                                    if (committedPage != state.currentPage) {
                                        viewModel.onPageSelected(committedPage)
                                    }
                                }
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                HorizontalPager(
                                    state = singlePagerState,
                                    userScrollEnabled = !isAnyZoomed,
                                    beyondViewportPageCount = 1,
                                    key = { "single_${activeScript.id}_${it + 1}" },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("mushaf_pager")
                                ) { pageIdx ->
                                    val pg = pageIdx + 1
                                    val boxes = if (pg == state.currentPage) state.pageBoxes else emptyList()
                                    val initialAyahs = if (pg == state.currentPage) state.pageAyahs else emptyList()
                                    val initialScripts = if (pg == state.currentPage) state.pageScriptTexts else emptyMap()
                                    val pageIsZoomed = zoomedPage == pg
                                    BoxWithConstraints(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(
                                                horizontal = if (pageIsZoomed) 0.dp else 2.dp,
                                                vertical = if (pageIsZoomed) 0.dp else 4.dp
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val pageAspect = if (activeScript == ArabicScript.INDOPAK) {
                                            IndoPakPageCatalog.PDF_PAGE_ASPECT
                                        } else {
                                            1024f / 1656f
                                        }
                                        val fitsByHeight = maxHeight > 0.dp && (maxWidth / maxHeight) > pageAspect
                                        val pageCardModifier = when {
                                            pageIsZoomed -> Modifier.fillMaxSize()
                                            fitsByHeight -> Modifier.fillMaxHeight()
                                            else -> Modifier.fillMaxWidth()
                                        }
                                        MushafPageCard(
                                            page = pg,
                                            script = activeScript,
                                            boxes = boxes,
                                            allSurahs = state.allSurahs,
                                            initialAyahs = initialAyahs,
                                            initialScriptTexts = initialScripts,
                                            onLoadScriptPage = { p, s -> viewModel.loadScriptPageData(p, s) },
                                            highlightedAyahGlobal = null,
                                            isLandingHighlight = false,
                                            isNight = isNight,
                                            isArabicUi = isArabic,
                                            hdPageManager = container.hdPageManager,
                                            onToggleBars = { viewModel.toggleBars() },
                                            onTapPageNormalized = { _, _ -> viewModel.toggleBars() },
                                            onLongPressNormalized = { nx, ny ->
                                                viewModel.selectAyahByTap(nx, ny)
                                            },
                                            onSelectAyah = { viewModel.selectAyah(it) },
                                            onZoomStateChanged = { zoomed ->
                                                if (zoomed) zoomedPage = pg
                                                else if (zoomedPage == pg) zoomedPage = null
                                            },
                                            onZoomStarted = { viewModel.hideBars() },
                                            externalZoomCommand = if (pg == state.currentPage) crownZoomCommand else null,
                                            onZoomScaleChanged = { s ->
                                                if (pg == state.currentPage) currentMushafZoom = s
                                            },
                                            onSwipeFlipPage = { delta ->
                                                val targetPage = (pg + delta).coerceIn(1, totalPages)
                                                if (targetPage != pg) {
                                                    zoomedPage = null
                                                    scope.launch {
                                                        singlePagerState.animateScrollToPage(targetPage - 1)
                                                    }
                                                }
                                            },
                                            modifier = pageCardModifier
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Text Mode Reader (Section 8.5.1)
                TextModeReaderContent(
                    state = state,
                    highlightedAyahGlobal = null,
                    isLandingHighlight = false,
                    isNight = isNight,
                    onTapBackground = { viewModel.toggleBars() },
                    onTapAyah = { ayahId ->
                        val found = state.pageAyahs.firstOrNull { it.globalIndex == ayahId }
                        if (found != null) {
                            viewModel.selectAyah(found)
                        } else {
                            scope.launch {
                                container.quranRepository.getAyah(ayahId)?.let { viewModel.selectAyah(it) }
                            }
                        }
                    },
                    onSelectSurah = { nextSurahId -> viewModel.openSurah(nextSurahId, 1) },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Tap anywhere outside the open mini arc dial to close it smoothly
            if (pageDialOpen && (state.barsVisible || state.isFocusLocked) && state.settings.readingMode == ReadingMode.MUSHAF) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = { pageDialOpen = false })
                        }
                )
            }

            // Bottom center page trigger + hold-to-open 5-number mini rotary arc dial
            val dialBottomPadding by animateDpAsState(
                targetValue = if (state.isFocusLocked) 2.dp else 74.dp,
                label = "dial_bottom_pad"
            )
            AnimatedVisibility(
                visible = (state.barsVisible || state.isFocusLocked) && state.settings.readingMode == ReadingMode.MUSHAF,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = dialBottomPadding)
            ) {
                PageArcDial(
                    currentPage = state.currentPage,
                    arcOpen = pageDialOpen,
                    onArcOpenChange = { pageDialOpen = it },
                    onPageSelected = { selectedPage ->
                        if (selectedPage in 1..state.totalPages) {
                            viewModel.onPageSelected(selectedPage)
                        }
                    },
                    isNight = isNight,
                    isArabic = isArabic,
                    maxPage = state.totalPages,
                    displayOffset = IndoPakPageCatalog.displayOffsetFor(activeScript)
                )
            }

            // Watch Winding Crown zoom dial pinned on right edge at the exact level of the page number trigger
            // Hidden in locked-eye focus mode per user request
            val crownBottomPadding by animateDpAsState(
                targetValue = (dialBottomPadding - 24.dp).coerceAtLeast(0.dp),
                label = "crown_bottom_pad"
            )
            AnimatedVisibility(
                visible = state.barsVisible && !state.isFocusLocked && state.settings.readingMode == ReadingMode.MUSHAF,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(AbsoluteAlignment.BottomRight)
                    .navigationBarsPadding()
                    .padding(bottom = crownBottomPadding)
            ) {
                MushafZoomCrown(
                    currentScale = currentMushafZoom,
                    compactHeight = false,
                    onStepToScale = { targetScale ->
                        currentMushafZoom = targetScale
                        crownCommandSeq += 1
                        crownZoomCommand = crownCommandSeq to targetScale
                    }
                )
            }

            // Top Bar (56dp + statusBarsPadding) — Solid Opaque Bar
            AnimatedVisibility(
                visible = state.barsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                val surahTitle = state.currentSurah?.let {
                    if (isArabic) ArabicDiacriticsHelper.formatForScript(it.nameArabic, activeScript)
                    else it.nameTransliteration
                } ?: ""
                val topBarFill = barBg

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(topBarFill)
                        .pointerInput(Unit) {
                            // Absorb blank taps on header so tapping header never hides it.
                            detectTapGestures(onTap = {})
                        }
                        .testTag("reader_top_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .height(QuranDimens.TopBarHeight)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircleIconButton(
                            icon = MushafPremiumIcons.Back,
                            contentDescription = stringResource(R.string.action_back),
                            onClick = onBack,
                            containerColor = barBg,
                            iconTint = barText,
                            borderColor = barDivider,
                            modifier = Modifier.testTag("reader_back_button")
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.setShowJumpToSurah(true) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("reader_surah_picker"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = surahTitle,
                                    style = if (isArabic) QuranTypographyTokens.arabicListName(activeScript) else QuranTypographyTokens.SectionTitle,
                                    color = barText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(
                                    imageVector = Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = barText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = stringResource(
                                    R.string.page_of_total,
                                    IndoPakPageCatalog.displayPageNumber(state.currentPage, activeScript),
                                    IndoPakPageCatalog.maxDisplayPageFor(activeScript),
                                    state.currentJuz
                                ),
                                style = QuranTypographyTokens.Caption,
                                color = barSubText,
                                maxLines = 1
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            val activeGreenColor = if (isNight || colors.isDark) Color(0xFF34D399) else Color(0xFF1B8E5A)
                            val eyeDesc = stringResource(
                                if (state.isFocusLocked) R.string.reader_unlock_focus else R.string.reader_lock_focus
                            )
                            CircleIconButton(
                                icon = if (state.isFocusLocked) MushafPremiumIcons.EyeLocked else MushafPremiumIcons.EyeOpen,
                                contentDescription = eyeDesc,
                                onClick = { viewModel.setFocusLocked(!state.isFocusLocked) },
                                containerColor = if (state.isFocusLocked) activeGreenColor.copy(alpha = 0.18f) else barBg,
                                iconTint = if (state.isFocusLocked) activeGreenColor else colors.primary,
                                borderColor = if (state.isFocusLocked) activeGreenColor else barDivider,
                                modifier = Modifier.testTag(if (state.isFocusLocked) "reader_unlock_button" else "reader_lock_button")
                            )
                            CircleIconButton(
                                icon = MushafPremiumIcons.Translation,
                                contentDescription = stringResource(R.string.sheet_translation),
                                onClick = { viewModel.setShowLiveTranslation(!state.showLiveTranslation) },
                                containerColor = if (state.showLiveTranslation) colors.primarySoft else barBg,
                                iconTint = if (state.showLiveTranslation) colors.primary else barText,
                                borderColor = if (state.showLiveTranslation) colors.primary else barDivider,
                                modifier = Modifier.testTag("reader_translation_button")
                            )
                            CircleIconButton(
                                icon = MushafPremiumIcons.Search,
                                contentDescription = stringResource(R.string.reader_search),
                                onClick = { onOpenSearchForSurah(state.currentSurah?.id ?: 1) },
                                containerColor = barBg,
                                iconTint = barText,
                                borderColor = barDivider,
                                modifier = Modifier.testTag("reader_search_button")
                            )
                        }
                    }
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = barDivider
                    )
                }
            }

            // Floating Solid Opaque Bottom Dock
            AnimatedVisibility(
                visible = state.barsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 6.dp)
            ) {
                val dockFill = barBg
                val isNeuDock = colors.isNeumorphic && !isNight
                val dockBorderStroke = when {
                    isNight -> BorderStroke(0.85.dp, barDivider)
                    colors.isRainGlass -> BorderStroke(0.85.dp, Color(0x528BB8F0))
                    colors.isDayNight -> BorderStroke(0.85.dp, colors.divider)
                    isNeuDock -> neumorphicBevelBorder(isDark = colors.isDark, width = 1.dp)
                    else -> BorderStroke(0.85.dp, colors.divider)
                }
                Box(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .then(
                            if (isNeuDock) {
                                Modifier.neumorphicExtruded(
                                    cornerRadius = 28.dp,
                                    isDark = colors.isDark,
                                    offset = 4.5.dp,
                                    blurRadius = 8.5.dp
                                )
                            } else {
                                Modifier
                            }
                        )
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = dockFill,
                        border = dockBorderStroke,
                        shadowElevation = if (colors.isClassic && !isNight) 4.dp else 0.dp,
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                // Absorb blank taps inside bottom pill so tapping pill never hides it.
                                detectTapGestures(onTap = {})
                            }
                            .testTag("reader_bottom_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    when {
                                        isNeuDock -> Modifier.background(neumorphicFaceBrush(colors, dockFill))
                                        colors.isAtmospheric && !isNight -> Modifier
                                        else -> Modifier.background(dockFill)
                                    }
                                )
                                .height(64.dp)
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ReaderBottomAction(
                                icon = MushafPremiumIcons.Rotate,
                                label = stringResource(R.string.reader_rotate),
                                tint = if (isLandscapeNow || requestedLandscape) colors.primary else barText,
                                onClick = {
                                    val nextLandscape = !(isLandscapeNow || requestedLandscape)
                                    requestedLandscape = nextLandscape
                                    runCatching {
                                        activity?.requestedOrientation = if (nextLandscape) {
                                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                        } else {
                                            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reader_rotate_button")
                            )
                            ReaderBottomAction(
                                icon = MushafPremiumIcons.Tafsir,
                                label = stringResource(R.string.sheet_tafsir),
                                tint = barText,
                                onClick = { viewModel.openTafsir() },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reader_tafsir_button")
                            )

                            // Center 56dp solid emerald Play/Pause circle
                            val isAudioPlaying = audioState.isActive && audioState.isPlaying
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 2.dp)
                                    .size(QuranDimens.PlayButtonSize)
                                    .then(
                                        if (isNeuDock) {
                                            Modifier.quranOuterShadow(cornerRadius = 28.dp, isDark = false, alpha = 0.16f)
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                Surface(
                                    onClick = {
                                        if (audioState.isActive) {
                                            container.audioController.togglePlayPause()
                                        } else {
                                            viewModel.playFromPageTop { needsDownloadSurah ->
                                                onOpenAudio(needsDownloadSurah)
                                            }
                                        }
                                    },
                                    shape = CircleShape,
                                    color = colors.primaryDark,
                                    border = BorderStroke(1.dp, colors.primaryDark),
                                    shadowElevation = 0.dp,
                                    tonalElevation = 0.dp,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("reader_play_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(colors.primary, colors.primaryDark)
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isAudioPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = stringResource(
                                                if (isAudioPlaying) R.string.action_pause else R.string.reader_play
                                            ),
                                            tint = Color.White,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                            }

                            ReaderBottomAction(
                                icon = MushafPremiumIcons.GoToGrid,
                                label = stringResource(R.string.reader_go_to),
                                tint = barText,
                                onClick = { viewModel.setShowGoToPage(true) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reader_go_to_button")
                            )
                            ReaderBottomAction(
                                icon = MushafPremiumIcons.MoreDots,
                                label = stringResource(R.string.tab_more),
                                tint = barText,
                                onClick = { viewModel.setShowReaderSheet(true) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reader_more_button")
                            )
                        }
                    }
                }
            }

            // When Focus Mode is locked (top bar hidden) or zoomed while bars hidden, keep the locked Eye unlock button anchored cleanly at top-end
            AnimatedVisibility(
                visible = !state.barsVisible && (state.isFocusLocked || isAnyZoomed),
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 8.dp, end = 12.dp)
            ) {
                val activeGreenColor = if (isNight || colors.isDark) Color(0xFF34D399) else Color(0xFF1B8E5A)
                val eyeTint = if (state.isFocusLocked) activeGreenColor else colors.primary
                val eyeBorder = if (state.isFocusLocked) {
                    activeGreenColor.copy(alpha = 0.85f)
                } else {
                    colors.primary.copy(alpha = 0.55f)
                }
                val eyeFill = if (state.isFocusLocked) {
                    activeGreenColor.copy(alpha = if (isNight || colors.isDark) 0.18f else 0.12f)
                } else {
                    barBg.copy(alpha = 0.96f)
                }
                val eyeDesc = stringResource(
                    if (state.isFocusLocked) R.string.reader_unlock_focus else R.string.reader_lock_focus
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(
                            onClickLabel = eyeDesc,
                            onClick = { viewModel.setFocusLocked(!state.isFocusLocked) }
                        )
                        .testTag(if (state.isFocusLocked) "reader_unlock_button" else "reader_lock_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(PageDialTriggerSize)
                            .clip(CircleShape)
                            .background(barBg.copy(alpha = 0.96f))
                            .background(if (state.isFocusLocked) eyeFill else Color.Transparent)
                            .border(1.dp, eyeBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (state.isFocusLocked) MushafPremiumIcons.EyeLocked else MushafPremiumIcons.EyeOpen,
                            contentDescription = eyeDesc,
                            tint = eyeTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Live real-time translation panel synced with the currently displayed page
            AnimatedVisibility(
                visible = state.showLiveTranslation && state.settings.readingMode == ReadingMode.MUSHAF,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = if (isLandscapeNow) {
                    Modifier
                        .align(Alignment.CenterEnd)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(
                            top = if (state.barsVisible) 60.dp else 8.dp,
                            bottom = if (state.barsVisible) 76.dp else 10.dp
                        )
                        .widthIn(min = 290.dp, max = 380.dp)
                        .fillMaxWidth(0.42f)
                        .fillMaxHeight()
                } else {
                    Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(
                            bottom = if (state.barsVisible) 76.dp else 0.dp
                        )
                        .fillMaxWidth()
                        .fillMaxHeight(0.42f)
                }
            ) {
                val surahTitle = state.currentSurah?.let {
                    if (isArabic) ArabicDiacriticsHelper.formatForScript(it.nameArabic, activeScript)
                    else it.nameTransliteration
                } ?: ""
                val effectiveTrId = if (state.settings.selectedTranslationId == "none") "en.sahih" else state.settings.selectedTranslationId
                val activeLiveAudioGlobal = narrationState.activeKey
                    ?.takeIf { it.startsWith("tr_${effectiveTrId}_") && (narrationState.isPlaying || narrationState.isLoading) }
                    ?.substringAfterLast('_')
                    ?.toIntOrNull()
                LivePageTranslationPanel(
                    currentPage = state.currentPage,
                    surahName = surahTitle,
                    selectedTranslationId = state.settings.selectedTranslationId,
                    availableTranslations = state.availableTranslations,
                    translations = state.pageTranslations,
                    isLoading = state.isLoadingTranslations,
                    isNightMode = isNight,
                    isLandscapeSidePane = isLandscapeNow,
                    activeAudioAyahGlobal = activeLiveAudioGlobal,
                    isAudioLoading = activeLiveAudioGlobal != null && narrationState.isLoading,
                    onToggleAyahTranslationAudio = { item ->
                        val key = "tr_${effectiveTrId}_${item.globalIndex}"
                        val langKey = DownloadRepository.translationAudioLangKey(effectiveTrId)
                        val url = DownloadRepository.translationAudioUrlForPack(effectiveTrId, item.surahId, item.number)
                        if (audioState.isPlaying) container.audioController.pause()
                        if (url != null && langKey != null) {
                            val cached = container.downloadRepository.translationAudioFile(langKey, item.surahId, item.number)
                            narrationPlayer.playAudioSource(key = key, localFile = cached, streamUrl = url)
                        } else if (!item.translationText.isNullOrBlank()) {
                            val langName = when {
                                effectiveTrId.startsWith("ur.") -> "Urdu"
                                effectiveTrId.startsWith("ar.") -> "Arabic"
                                else -> "English"
                            }
                            narrationPlayer.speakText(key = key, text = item.translationText, languageName = langName)
                        }
                    },
                    onSelectTranslation = { packId ->
                        narrationPlayer.stop()
                        viewModel.switchTranslationEdition(packId)
                    },
                    onOpenAllLanguages = {
                        narrationPlayer.stop()
                        viewModel.setShowLiveTranslation(false)
                        onOpenTranslation()
                    },
                    onDismiss = {
                        narrationPlayer.stop()
                        viewModel.setShowLiveTranslation(false)
                    }
                )
            }
        }
    }

    // Reader More Sheet
    if (state.showReaderSheet) {
        ReaderMoreBottomSheet(
            state = state,
            isNightMode = isNight,
            onDismiss = { viewModel.setShowReaderSheet(false) },
            onToggleBookmark = { viewModel.togglePageBookmark() },
            onAddNote = { viewModel.openNoteEditorForSelectedOrPage() },
            onShare = {
                val shareText = viewModel.buildShareTextForPageOrAyah()
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }
                val chooser = Intent.createChooser(intent, null).apply {
                    if (activity == null) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { (activity ?: context).startActivity(chooser) }
            },
            onCopyText = {
                val txt = viewModel.buildCopyTextForPageOrAyah()
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Quran", txt))
                viewModel.setShowReaderSheet(false)
                scope.launch { snackbarHostState.showSnackbar(copiedMsg) }
            },
            onOpenTranslation = {
                viewModel.setShowReaderSheet(false)
                onOpenTranslation()
            },
            onOpenTafsir = { viewModel.openTafsir() },
            onToggleNightMode = { viewModel.toggleNightMode() },
            onOpenSettings = {
                viewModel.setShowReaderSheet(false)
                onOpenSettings()
            },
            onOpenGoToPage = {
                viewModel.setShowReaderSheet(false)
                viewModel.setShowGoToPage(true)
            },
            onOpenJumpToSurah = {
                viewModel.setShowReaderSheet(false)
                viewModel.setShowJumpToSurah(true)
            },
            onTogglePageView = { viewModel.togglePageView() },
            onSelectArabicScript = { viewModel.setArabicScript(it) },
            onToggleHifzMode = { viewModel.toggleHifzHideText() },
            onToggleTajweedHints = { viewModel.toggleTajweedHints() },
            playbackSpeed = audioState.speed,
            onSelectPlaybackSpeed = { speed -> container.audioController.setSpeed(speed) }
        )
    }

    // Ayah Action Sheet
    state.selectedAyah?.let { sel ->
        val displayArabic = state.pageScriptTexts[sel.ayah.globalIndex]
            ?: state.companionScriptTexts[sel.ayah.globalIndex]
            ?: ArabicDiacriticsHelper.formatForScript(sel.ayah.textUthmani, activeScript)
        val effectiveTrId = if (state.settings.selectedTranslationId == "none") "en.sahih" else state.settings.selectedTranslationId
        val verifiedUrduSpeakers = remember(effectiveTrId) {
            if (effectiveTrId.startsWith("ur.")) DownloadRepository.verifiedSpeakersForPack(effectiveTrId) else emptyList()
        }
        var selectedUrduSpeakerId by remember(sel.ayah.globalIndex, effectiveTrId) {
            mutableStateOf(
                if (effectiveTrId == "ur.jalandhry" || effectiveTrId == "ur.farhat") effectiveTrId
                else verifiedUrduSpeakers.firstOrNull()?.id
            )
        }
        val activeAudioSpeakerId = if (effectiveTrId.startsWith("ur.") && selectedUrduSpeakerId != null) {
            selectedUrduSpeakerId!!
        } else {
            effectiveTrId
        }
        val ayahTrAudioKey = "tr_${activeAudioSpeakerId}_${sel.ayah.globalIndex}"
        val hasTrAudio = DownloadRepository.hasTranslationAudio(activeAudioSpeakerId)
        val speakerLabel = DownloadRepository.translationAudioSpeakerLabel(activeAudioSpeakerId)
        val isTrAudioPlaying = narrationState.activeKey == ayahTrAudioKey && narrationState.isPlaying
        val isTrAudioLoading = narrationState.activeKey == ayahTrAudioKey && narrationState.isLoading
        val isThisSingleAyahPlaying = audioState.isActive &&
            audioState.isSingleAyahMode &&
            audioState.surahId == sel.ayah.surahId &&
            audioState.currentAyahNumber == sel.ayah.number &&
            audioState.isPlaying
        AyahActionBottomSheet(
            info = sel,
            displayArabicText = displayArabic,
            isNightMode = isNight,
            isAyahAudioDownloaded = state.isSelectedAyahAudioDownloaded,
            isDownloadingAyah = state.isDownloadingSelectedAyah,
            isSurahAudioDownloaded = state.isSelectedSurahAudioDownloaded,
            hasTranslationAudio = hasTrAudio,
            translationAudioSpeakerLabel = speakerLabel,
            verifiedUrduSpeakers = verifiedUrduSpeakers,
            selectedSpeakerId = selectedUrduSpeakerId,
            isTranslationAudioPlaying = isTrAudioPlaying,
            isTranslationAudioLoading = isTrAudioLoading,
            isSingleAyahPlaying = isThisSingleAyahPlaying,
            onDismiss = {
                if (narrationState.activeKey == ayahTrAudioKey) narrationPlayer.stop()
                viewModel.dismissSelectedAyah()
            },
            onListenSingleAyah = {
                narrationPlayer.stop()
                viewModel.playSingleAyah(sel.ayah) { err ->
                    scope.launch { snackbarHostState.showSnackbar(err) }
                }
            },
            onPlayFromHere = {
                narrationPlayer.stop()
                viewModel.dismissSelectedAyah()
                viewModel.playFromAyah(sel.ayah) { needsDownloadSurah ->
                    onOpenAudio(needsDownloadSurah)
                }
            },
            onSelectTranslationSpeaker = { spId ->
                narrationPlayer.stop()
                selectedUrduSpeakerId = spId
            },
            onToggleTranslationAudio = {
                val langKey = DownloadRepository.translationAudioLangKey(activeAudioSpeakerId)
                val url = DownloadRepository.translationAudioUrlForPack(activeAudioSpeakerId, sel.ayah.surahId, sel.ayah.number)
                if (audioState.isPlaying) container.audioController.pause()
                if (url != null && langKey != null) {
                    val cached = container.downloadRepository.translationAudioFile(langKey, sel.ayah.surahId, sel.ayah.number)
                    narrationPlayer.playAudioSource(key = ayahTrAudioKey, localFile = cached, streamUrl = url)
                } else if (!sel.translation.isNullOrBlank()) {
                    val langName = when {
                        effectiveTrId.startsWith("ur.") -> "Urdu"
                        effectiveTrId.startsWith("ar.") -> "Arabic"
                        else -> "English"
                    }
                    narrationPlayer.speakText(key = ayahTrAudioKey, text = sel.translation, languageName = langName)
                }
            },
            onDownloadAyah = {
                viewModel.downloadSelectedAyahAudio { res ->
                    scope.launch {
                        val msg = if (res.isSuccess) {
                            "Ayah ${sel.ayah.surahId}:${sel.ayah.number} audio downloaded."
                        } else {
                            res.exceptionOrNull()?.message ?: "Could not download ayah audio."
                        }
                        snackbarHostState.showSnackbar(msg)
                    }
                }
            },
            onDownloadSurah = {
                viewModel.downloadSelectedSurahAudio { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            },
            onToggleBookmark = { viewModel.toggleSelectedAyahBookmark() },
            onEditNote = { viewModel.openNoteEditorForSelectedOrPage() },
            onOpenTafsir = {
                narrationPlayer.stop()
                viewModel.openTafsir(sel.ayah)
            },
            onCopy = {
                val copyText = viewModel.buildCopyTextForPageOrAyah()
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Quran", copyText))
                viewModel.dismissSelectedAyah()
                scope.launch { snackbarHostState.showSnackbar(copiedMsg) }
            },
            onShare = {
                val shareText = viewModel.buildShareTextForPageOrAyah()
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }
                val chooser = Intent.createChooser(intent, null).apply {
                    if (activity == null) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { (activity ?: context).startActivity(chooser) }
            }
        )
    }

    if (state.showGoToPage) {
        GoToPageDialog(
            currentPage = state.currentPage,
            maxPage = state.totalPages,
            displayOffset = IndoPakPageCatalog.displayOffsetFor(activeScript),
            isNightMode = isNight,
            onConfirm = { pg ->
                viewModel.setShowGoToPage(false)
                viewModel.onPageSelected(pg)
            },
            onDismiss = { viewModel.setShowGoToPage(false) }
        )
    }

    if (state.showJumpToSurah) {
        JumpToSurahSheet(
            surahs = state.allSurahs,
            isArabicUi = isArabic,
            isNightMode = isNight,
            onSelectSurah = { sId -> viewModel.openSurah(sId) },
            onDismiss = { viewModel.setShowJumpToSurah(false) }
        )
    }

    state.editingNoteAyah?.let { info ->
        NoteEditorDialog(
            info = info,
            isNightMode = isNight,
            onSave = { txt -> viewModel.saveNote(txt) },
            onDismiss = { viewModel.dismissNoteEditor() }
        )
    }

    state.tafsirSheet?.let { tafsirState ->
        val tafsirAudioKey = "tafsir_${tafsirState.ayahGlobalIndex}_${tafsirState.selectedPack.id}"
        val isTafsirAudioPlaying = narrationState.activeKey == tafsirAudioKey && narrationState.isPlaying
        val isTafsirAudioLoading = narrationState.activeKey == tafsirAudioKey && narrationState.isLoading
        TafsirBottomSheet(
            state = tafsirState,
            isNightMode = isNight,
            isTafsirAudioPlaying = isTafsirAudioPlaying,
            isTafsirAudioLoading = isTafsirAudioLoading,
            onToggleTafsirAudio = {
                if (audioState.isPlaying) container.audioController.pause()
                narrationPlayer.speakText(
                    key = tafsirAudioKey,
                    text = tafsirState.tafsirBody,
                    languageName = tafsirState.selectedPack.language
                )
            },
            onSelectEdition = { id ->
                narrationPlayer.stop()
                viewModel.switchTafsirEdition(id)
            },
            onSelectAyah = { ayah ->
                narrationPlayer.stop()
                viewModel.selectTafsirAyah(ayah)
            },
            onNavigateAyah = { delta ->
                narrationPlayer.stop()
                viewModel.navigateTafsirAyah(delta)
            },
            onDownloadOffline = { viewModel.downloadSelectedTafsirOffline() },
            onCancelDownload = { viewModel.cancelTafsirDownload() },
            onRetry = { viewModel.retryTafsirLoad() },
            onDismiss = {
                narrationPlayer.stop()
                viewModel.dismissTafsir()
            }
        )
    }
}

@Composable
private fun ReaderBottomAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    com.example.ui.components.TactileHapticOnPress(interactionSource)
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .tactile3DPress(pressed = pressed, depthScale = 0.88f, tiltXDeg = 16f, pressDropDp = 2.2f)
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true, color = tint.copy(alpha = 0.14f)),
                onClick = onClick
            )
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = QuranTypographyTokens.Caption.copy(fontSize = 11.5.sp),
            color = tint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MushafPageCard(
    page: Int,
    script: ArabicScript,
    boxes: List<AyahBoxEntity>,
    allSurahs: List<SurahEntity>,
    initialAyahs: List<AyahEntity>,
    initialScriptTexts: Map<Int, String>,
    onLoadScriptPage: suspend (Int, ArabicScript) -> Pair<List<AyahEntity>, Map<Int, String>>,
    highlightedAyahGlobal: Int?,
    isLandingHighlight: Boolean = false,
    isNight: Boolean,
    isArabicUi: Boolean,
    hdPageManager: HdPageManager,
    onToggleBars: () -> Unit,
    onTapPageNormalized: (Float, Float) -> Unit,
    onLongPressNormalized: (Float, Float) -> Unit,
    onSelectAyah: (AyahEntity) -> Unit,
    onZoomStateChanged: (Boolean) -> Unit,
    onZoomStarted: () -> Unit = {},
    externalZoomCommand: Pair<Int, Float>? = null,
    onZoomScaleChanged: (Float) -> Unit = {},
    onSwipeFlipPage: ((Int) -> Unit)? = null,
    inBookSpread: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hdVersion by hdPageManager.cachedVersion.collectAsStateWithLifecycle()
    val surahMap = remember(allSurahs) { allSurahs.associateBy { it.id } }
    val hdFile = remember(page, hdVersion, script) {
        hdPageManager.cachedFileOrNull(page, script)
    }
    val scriptHdBoxes = remember(page, hdVersion, script) {
        if (script == ArabicScript.IMLAEI) hdPageManager.cachedBoxesOrNull(page, script) else null
    }
    val assetUri = "file:///android_asset/pages/page${page.toString().padStart(3, '0')}.png"
    var scale by remember(page, script) { mutableFloatStateOf(1f) }
    var zoomingOut by remember(page, script) { mutableStateOf(false) }
    var offset by remember(page, script) { mutableStateOf(Offset.Zero) }
    var zoomAnimJob by remember(page, script) { mutableStateOf<Job?>(null) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var retryTick by remember(page, script) { mutableStateOf(0) }
    var indoPakLoading by remember(page, script, retryTick) {
        mutableStateOf(script == ArabicScript.INDOPAK && hdFile == null)
    }
    var indoPakFailed by remember(page, script, retryTick) { mutableStateOf(false) }

    val isZoomed = scale > 1.02f
    LaunchedEffect(isZoomed) {
        onZoomStateChanged(isZoomed)
    }
    LaunchedEffect(scale) {
        onZoomScaleChanged(scale)
    }
    LaunchedEffect(externalZoomCommand) {
        val cmd = externalZoomCommand ?: return@LaunchedEffect
        if (inBookSpread) return@LaunchedEffect
        val targetScale = cmd.second.coerceIn(1f, 4f)
        zoomAnimJob?.cancel()
        val startScale = scale
        val startOffset = offset
        val targetOffset = if (targetScale <= 1.02f || boxSize.width <= 0 || boxSize.height <= 0) {
            Offset.Zero
        } else {
            val ratio = targetScale / startScale.coerceAtLeast(1f)
            val maxOffsetX = (boxSize.width * (targetScale - 1f)) / 2f
            val maxOffsetY = (boxSize.height * (targetScale - 1f)) / 2f
            Offset(
                x = (startOffset.x * ratio).coerceIn(-maxOffsetX, maxOffsetX),
                y = (startOffset.y * ratio).coerceIn(-maxOffsetY, maxOffsetY)
            )
        }
        zoomingOut = false
        zoomAnimJob = scope.launch {
            val anim = Animatable(0f)
            anim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 160, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
            ) {
                val t = value
                scale = startScale + (targetScale - startScale) * t
                offset = Offset(
                    x = startOffset.x + (targetOffset.x - startOffset.x) * t,
                    y = startOffset.y + (targetOffset.y - startOffset.y) * t
                )
            }
            scale = targetScale
            offset = targetOffset
        }
    }

    LaunchedEffect(page, script, surahMap, retryTick) {
        when (script) {
            ArabicScript.UTHMANI -> Unit // All 604 Uthmani pages are pre-bundled offline in assets/pages/
            ArabicScript.INDOPAK -> {
                indoPakFailed = false
                if (hdPageManager.cachedFileOrNull(page, ArabicScript.INDOPAK) == null) {
                    indoPakLoading = true
                    val ok = hdPageManager.ensureIndoPakPageReady(page)
                    indoPakLoading = false
                    indoPakFailed = !ok
                } else {
                    indoPakLoading = false
                }
                hdPageManager.ensureIndoPakPageAndPrefetch(page)
            }
            ArabicScript.IMLAEI -> if (surahMap.isNotEmpty()) {
                hdPageManager.ensureScriptPageAndPrefetch(
                    page = page,
                    script = script,
                    surahMap = surahMap,
                    fetchPageData = onLoadScriptPage
                )
            }
        }
    }

    val scriptPageData by produceState(
        initialValue = initialAyahs to initialScriptTexts,
        page, script, initialAyahs, initialScriptTexts
    ) {
        if (script != ArabicScript.UTHMANI) {
            value = if (initialAyahs.isNotEmpty() && initialScriptTexts.isNotEmpty() && script == ArabicScript.IMLAEI) {
                initialAyahs to initialScriptTexts
            } else {
                onLoadScriptPage(page, script)
            }
        }
    }
    val hitTester = remember(page, script) { ScriptMushafHitTester() }

    // Crisp ink enhancement so calligraphic strokes and diacritics (zabar/zeer/paesh) stand out sharply
    val crispInkColorFilter = remember {
        val contrast = 1.10f
        val bias = -10f
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    contrast, 0f, 0f, 0f, bias,
                    0f, contrast, 0f, 0f, bias,
                    0f, 0f, contrast, 0f, bias,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    val usingIndoPakScanPng = script == ArabicScript.INDOPAK && hdFile != null
    val usingImlaeiHdPng = script == ArabicScript.IMLAEI && hdFile != null && scriptHdBoxes != null
    val usingScanImage = script == ArabicScript.UTHMANI || usingIndoPakScanPng || usingImlaeiHdPng

    val outerPaperColor = when {
        !usingScanImage && isNight -> Color(0xFF1A1E26)
        isNight && isZoomed -> ReaderNightNeutral
        else -> PaperLight
    }
    val frameModifier = when {
        isZoomed -> Modifier.fillMaxSize()
        inBookSpread -> Modifier.fillMaxSize()
        script == ArabicScript.INDOPAK -> Modifier.aspectRatio(IndoPakPageCatalog.PDF_PAGE_ASPECT)
        script != ArabicScript.UTHMANI -> Modifier.aspectRatio(1024f / 1656f)
        else -> Modifier
            .aspectRatio(1024f / 1656f)
            .border(1.2.dp, GoldAccent.copy(alpha = 0.65f))
            .padding(2.dp)
            .border(0.7.dp, GoldAccent.copy(alpha = 0.42f))
    }

    fun toUnscaledOffset(tapOffset: Offset): Offset {
        if (boxSize.width <= 0 || boxSize.height <= 0) return tapOffset
        val cx = boxSize.width / 2f
        val cy = boxSize.height / 2f
        return Offset(
            x = (cx + (tapOffset.x - cx - offset.x) / scale).coerceIn(0f, boxSize.width.toFloat()),
            y = (cy + (tapOffset.y - cy - offset.y) / scale).coerceIn(0f, boxSize.height.toFloat())
        )
    }

    val fallbackAssetReq = if (script == ArabicScript.UTHMANI) {
        remember(page, retryTick) {
            ImageRequest.Builder(context)
                .data(assetUri)
                .size(coil.size.Size.ORIGINAL)
                .precision(Precision.EXACT)
                .allowHardware(false)
                .bitmapConfig(Bitmap.Config.ARGB_8888)
                .crossfade(false)
                .build()
        }
    } else null
    val hdRequest = remember(hdFile?.absolutePath) {
        hdFile?.let { file ->
            ImageRequest.Builder(context)
                .data(file)
                .size(coil.size.Size.ORIGINAL)
                .precision(Precision.EXACT)
                .allowHardware(false)
                .bitmapConfig(Bitmap.Config.ARGB_8888)
                .crossfade(false)
                .build()
        }
    }
    val assetPainter = fallbackAssetReq?.let { req ->
        rememberAsyncImagePainter(
            model = req,
            filterQuality = FilterQuality.High
        )
    }
    val hdPainter = hdRequest?.let { req ->
        rememberAsyncImagePainter(
            model = req,
            filterQuality = FilterQuality.High
        )
    }
    val activePainter = if (usingScanImage) {
        when {
            hdPainter != null && (script != ArabicScript.UTHMANI || hdPainter.state is AsyncImagePainter.State.Success) -> hdPainter
            assetPainter != null -> assetPainter
            else -> hdPainter
        }
    } else null

    Box(
        modifier = modifier
            .then(frameModifier)
            .clipToBounds()
            .background(outerPaperColor)
            .onSizeChanged { boxSize = it }
            .then(
                if (inBookSpread) {
                    // Let LandscapeOpenBookSpread own ALL single taps (hide/show bars) and double-taps (zoom)
                    // uniformly across both pages, spine, margins, and zoomed view.
                    // Only detect long-press here without consuming short taps.
                    Modifier.pointerInput(page, script, usingScanImage, activePainter) {
                        val longPressTimeoutMs = viewConfiguration.longPressTimeoutMillis
                        val touchSlopPx = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val longPressResult = withTimeoutOrNull(longPressTimeoutMs) {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    if (event.changes.count { it.pressed } >= 2) return@withTimeoutOrNull false
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull false
                                    if (!change.pressed) return@withTimeoutOrNull false
                                    if ((change.position - down.position).getDistance() > touchSlopPx) {
                                        return@withTimeoutOrNull false
                                    }
                                }
                            }
                            if (longPressResult == null && boxSize.width > 0 && boxSize.height > 0) {
                                val localUnscaled = toUnscaledOffset(down.position)
                                if (usingScanImage) {
                                    val intr = activePainter?.intrinsicSize ?: Size.Unspecified
                                    val fitted = computeFittedPageRect(
                                        containerWidth = boxSize.width.toFloat(),
                                        containerHeight = boxSize.height.toFloat(),
                                        intrinsicWidth = intr.width,
                                        intrinsicHeight = intr.height
                                    )
                                    if (fitted.width > 1f && fitted.height > 1f &&
                                        localUnscaled.x in fitted.left..fitted.right &&
                                        localUnscaled.y in fitted.top..fitted.bottom
                                    ) {
                                        val nx = ((localUnscaled.x - fitted.left) / fitted.width).coerceIn(0f, 1f)
                                        val ny = ((localUnscaled.y - fitted.top) / fitted.height).coerceIn(0f, 1f)
                                        onLongPressNormalized(nx, ny)
                                    }
                                } else {
                                    hitTester.findAyahAtRootOffset(localUnscaled)?.let(onSelectAyah)
                                }
                                do {
                                    val rel = awaitPointerEvent()
                                    rel.changes.forEach { it.consume() }
                                } while (rel.changes.any { it.pressed })
                            }
                        }
                    }
                } else {
                    val latestActivePainter by rememberUpdatedState(activePainter)
                    val latestUsingScan by rememberUpdatedState(usingScanImage)
                    val latestOnToggleBars by rememberUpdatedState(onToggleBars)
                    val latestOnTapPageNormalized by rememberUpdatedState(onTapPageNormalized)
                    val latestOnLongPressNormalized by rememberUpdatedState(onLongPressNormalized)
                    val latestOnSelectAyah by rememberUpdatedState(onSelectAyah)
                    val latestOnZoomStarted by rememberUpdatedState(onZoomStarted)
                    Modifier.pointerInput(page, script) {
                        detectTapGestures(
                            onTap = { tapOffset ->
                                if (boxSize.width > 0 && boxSize.height > 0 && latestUsingScan) {
                                    val localUnscaled = toUnscaledOffset(tapOffset)
                                    val intr = latestActivePainter?.intrinsicSize ?: Size.Unspecified
                                    val fitted = computeFittedPageRect(
                                        containerWidth = boxSize.width.toFloat(),
                                        containerHeight = boxSize.height.toFloat(),
                                        intrinsicWidth = intr.width,
                                        intrinsicHeight = intr.height
                                    )
                                    if (fitted.width > 1f && fitted.height > 1f &&
                                        localUnscaled.x in fitted.left..fitted.right &&
                                        localUnscaled.y in fitted.top..fitted.bottom
                                    ) {
                                        val nx = ((localUnscaled.x - fitted.left) / fitted.width).coerceIn(0f, 1f)
                                        val ny = ((localUnscaled.y - fitted.top) / fitted.height).coerceIn(0f, 1f)
                                        latestOnTapPageNormalized(nx, ny)
                                    } else {
                                        latestOnToggleBars()
                                    }
                                } else {
                                    // Single tap anywhere in Mushaf (portrait or zoomed) toggles header and pill cleanly
                                    latestOnToggleBars()
                                }
                            },
                            onDoubleTap = { tapOffset ->
                                zoomAnimJob?.cancel()
                                val startScale = scale
                                val startOffset = offset
                                val (targetScale, nextZoomingOut) = nextBidirectionalDoubleTapStep(startScale, zoomingOut)
                                zoomingOut = nextZoomingOut
                                if (targetScale > 1.02f) {
                                    latestOnZoomStarted()
                                }
                                val targetOffset = if (targetScale <= 1.02f || boxSize.width <= 0 || boxSize.height <= 0) {
                                    Offset.Zero
                                } else {
                                    val cx = boxSize.width / 2f
                                    val cy = boxSize.height / 2f
                                    val ratio = targetScale / startScale.coerceAtLeast(1f)
                                    val dx = tapOffset.x - cx
                                    val dy = tapOffset.y - cy
                                    val rawX = dx - (dx - startOffset.x) * ratio
                                    val rawY = dy - (dy - startOffset.y) * ratio
                                    val maxOffsetX = (boxSize.width * (targetScale - 1f)) / 2f
                                    val maxOffsetY = (boxSize.height * (targetScale - 1f)) / 2f
                                    Offset(
                                        x = rawX.coerceIn(-maxOffsetX, maxOffsetX),
                                        y = rawY.coerceIn(-maxOffsetY, maxOffsetY)
                                    )
                                }
                                zoomAnimJob = scope.launch {
                                    val anim = Animatable(0f)
                                    anim.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(durationMillis = 240, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
                                    ) {
                                        val t = value
                                        scale = startScale + (targetScale - startScale) * t
                                        offset = Offset(
                                            x = startOffset.x + (targetOffset.x - startOffset.x) * t,
                                            y = startOffset.y + (targetOffset.y - startOffset.y) * t
                                        )
                                    }
                                    scale = targetScale
                                    offset = targetOffset
                                }
                            },
                            onLongPress = { tapOffset ->
                                if (boxSize.width > 0 && boxSize.height > 0) {
                                    val localUnscaled = toUnscaledOffset(tapOffset)
                                    if (latestUsingScan) {
                                        val intr = latestActivePainter?.intrinsicSize ?: Size.Unspecified
                                        val fitted = computeFittedPageRect(
                                            containerWidth = boxSize.width.toFloat(),
                                            containerHeight = boxSize.height.toFloat(),
                                            intrinsicWidth = intr.width,
                                            intrinsicHeight = intr.height
                                        )
                                        if (fitted.width > 1f && fitted.height > 1f &&
                                            localUnscaled.x in fitted.left..fitted.right &&
                                            localUnscaled.y in fitted.top..fitted.bottom
                                        ) {
                                            val nx = ((localUnscaled.x - fitted.left) / fitted.width).coerceIn(0f, 1f)
                                            val ny = ((localUnscaled.y - fitted.top) / fitted.height).coerceIn(0f, 1f)
                                            latestOnLongPressNormalized(nx, ny)
                                        }
                                    } else {
                                        hitTester.findAyahAtRootOffset(localUnscaled)?.let(latestOnSelectAyah)
                                    }
                                }
                            }
                        )
                    }
                }
            )
            .then(
                if (inBookSpread) {
                    Modifier
                } else {
                    val latestOnPinchZoomStarted by rememberUpdatedState(onZoomStarted)
                    Modifier.pointerInput(page, script, onSwipeFlipPage) {
                        val edgeFlipThresholdPx = 68.dp.toPx()
                        val touchSlopPx = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var edgeOverscrollX = 0f
                            var totalDy = 0f
                            var movedBeyondSlop = false
                            var usedMultiTouch = false
                            var didFlip = false
                            do {
                                val event = awaitPointerEvent()
                                val pointerCount = event.changes.count { it.pressed }
                                if (pointerCount >= 2) {
                                    if (!usedMultiTouch) {
                                        latestOnPinchZoomStarted()
                                    }
                                    usedMultiTouch = true
                                    movedBeyondSlop = true
                                    edgeOverscrollX = 0f
                                }
                                if (pointerCount >= 2 || scale > 1.02f) {
                                    if (pointerCount == 1 && !movedBeyondSlop) {
                                        val primary = event.changes.firstOrNull { it.id == down.id }
                                        val radialDist = primary?.let { (it.position - down.position).getDistance() } ?: 0f
                                        if (radialDist > touchSlopPx) {
                                            movedBeyondSlop = true
                                        }
                                    }
                                    // Never consume short single-finger taps when zoomed so tap-to-hide/show always fires
                                    if (pointerCount >= 2 || movedBeyondSlop) {
                                        zoomAnimJob?.cancel()
                                        val zoomChange = event.calculateZoom()
                                        val panChange = event.calculatePan()
                                        val newScale = (scale * zoomChange).coerceIn(1f, 4f)
                                        if (newScale > 1.02f) {
                                            val maxOffsetX = (boxSize.width * (newScale - 1f)) / 2f
                                            val maxOffsetY = (boxSize.height * (newScale - 1f)) / 2f
                                            val prevOffsetX = offset.x
                                            val clampedX = (prevOffsetX + panChange.x).coerceIn(-maxOffsetX, maxOffsetX)
                                            val clampedY = (offset.y + panChange.y).coerceIn(-maxOffsetY, maxOffsetY)
                                            // Accumulate horizontal overscroll at zoomed edges so single-finger swipes flip pages cleanly
                                            if (!usedMultiTouch && pointerCount == 1 && onSwipeFlipPage != null) {
                                                totalDy += kotlin.math.abs(panChange.y)
                                                val overflowRight = (prevOffsetX + panChange.x) - maxOffsetX
                                                val overflowLeft = (prevOffsetX + panChange.x) + maxOffsetX
                                                when {
                                                    overflowRight > 0f -> edgeOverscrollX += overflowRight
                                                    overflowLeft < 0f -> edgeOverscrollX += overflowLeft
                                                    kotlin.math.abs(panChange.x) > 0f &&
                                                        ((edgeOverscrollX > 0f && panChange.x < 0f) ||
                                                            (edgeOverscrollX < 0f && panChange.x > 0f)) -> {
                                                        edgeOverscrollX += panChange.x
                                                    }
                                                }
                                            }
                                            scale = newScale
                                            offset = Offset(x = clampedX, y = clampedY)
                                            event.changes.forEach { it.consume() }
                                        } else {
                                            scale = 1f
                                            zoomingOut = false
                                            offset = Offset.Zero
                                        }
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                            if (!usedMultiTouch && !didFlip && onSwipeFlipPage != null &&
                                kotlin.math.abs(edgeOverscrollX) >= edgeFlipThresholdPx &&
                                kotlin.math.abs(edgeOverscrollX) > totalDy * 0.9f
                            ) {
                                didFlip = true
                                // RTL Mushaf: dragging finger right (+overscroll) goes to next page (+1), left (-overscroll) goes to previous page (-1)
                                val delta = if (edgeOverscrollX > 0f) 1 else -1
                                scale = 1f
                                zoomingOut = false
                                offset = Offset.Zero
                                onZoomStateChanged(false)
                                onSwipeFlipPage(delta)
                            }
                        }
                    }
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
        ) {
            if (usingScanImage) {
                if (activePainter == null || activePainter.state is AsyncImagePainter.State.Error) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(R.string.reader_missing_page),
                            style = QuranTypographyTokens.Body,
                            textAlign = TextAlign.Center,
                            color = Color(0xFF161B17)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        QuranPrimaryButton(
                            text = stringResource(R.string.action_retry),
                            onClick = { retryTick++ }
                        )
                    }
                } else {
                    if (activePainter.state is AsyncImagePainter.State.Loading) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(strokeWidth = 2.dp)
                        }
                    }
                    Image(
                        painter = activePainter,
                        contentDescription = "Quran page $page",
                        contentScale = ContentScale.Fit,
                        colorFilter = crispInkColorFilter,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Night mode dims the page with NightOverlay without inverting calligraphy
                if (isNight) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(NightOverlayColor)
                    )
                }
            } else if (script == ArabicScript.INDOPAK && indoPakLoading) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(
                            R.string.loading_indopak_page,
                            IndoPakPageCatalog.juzForPage(page),
                            page
                        ),
                        style = QuranTypographyTokens.Caption,
                        color = if (isNight) Color(0xFFBAC2D2) else Color(0xFF475049),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                val (pageAyahs, pageScripts) = scriptPageData
                if (pageAyahs.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(strokeWidth = 2.dp)
                    }
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        VectorScriptMushafPage(
                            page = page,
                            script = script,
                            ayahs = pageAyahs,
                            scriptTexts = pageScripts,
                            allSurahs = allSurahs,
                            highlightedAyahGlobal = highlightedAyahGlobal,
                            isLandingHighlight = isLandingHighlight,
                            isNight = isNight,
                            isArabicUi = isArabicUi,
                            hitTester = hitTester,
                            isZoomed = isZoomed,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (script == ArabicScript.INDOPAK && indoPakFailed) {
                            Surface(
                                onClick = { retryTick++ },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isNight) Color(0xDD1F2633) else Color(0xEEFFFFFF),
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.action_retry),
                                    style = QuranTypographyTokens.Caption,
                                    color = if (isNight) Color.White else Color(0xFF164A32),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Transient Zoom % readout pill while zooming in/out
        var showZoomBadge by remember(page, script) { mutableStateOf(false) }
        LaunchedEffect(scale) {
            if (scale > 1.02f) {
                showZoomBadge = true
                kotlinx.coroutines.delay(1100L)
                showZoomBadge = false
            } else {
                showZoomBadge = false
            }
        }
        AnimatedVisibility(
            visible = showZoomBadge && scale > 1.02f,
            enter = fadeIn(animationSpec = tween(140)),
            exit = fadeOut(animationSpec = tween(260)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 12.dp)
        ) {
            val pct = kotlin.math.round(scale * 100f).toInt()
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isNight) Color(0xD91A202C) else Color(0xD9111827),
                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.22f)),
                tonalElevation = 0.dp,
                shadowElevation = 2.dp
            ) {
                Text(
                    text = if (pct >= 395) "$pct% max" else "$pct%",
                    style = QuranTypographyTokens.Caption.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun TextModeReaderContent(
    state: ReaderUiState,
    highlightedAyahGlobal: Int?,
    isLandingHighlight: Boolean = false,
    isNight: Boolean,
    onTapBackground: () -> Unit,
    onTapAyah: (Int) -> Unit,
    onSelectSurah: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalQuranColors.current
    val activeScript = state.settings.arabicScript
    val paperBg = if (isNight) Color(0xFF21252E) else colors.paper
    val inkColor = if (isNight) Color(0xFFEAEDF5) else colors.textPrimary
    val secondaryInk = if (isNight) Color(0xFF949DB2) else colors.textSecondary
    val surah = state.currentSurah
    val showBismillah = surah != null && surah.id != 1 && surah.id != 9

    val rainTextBackdrop = remember {
        Brush.verticalGradient(
            colors = listOf(Color(0xC2070B12), Color(0xCC070B12))
        )
    }
    val dayNightTextBackdrop = remember(colors.isDark) {
        if (colors.isDark) {
            Brush.verticalGradient(listOf(Color(0xBC081022), Color(0xCC060C1A)))
        } else {
            Brush.verticalGradient(listOf(Color(0xDDF7FBFF), Color(0xEAEAF4FD)))
        }
    }
    Box(
        modifier = modifier
            .then(
                when {
                    isNight -> Modifier.background(paperBg)
                    colors.isRainGlass -> Modifier.background(rainTextBackdrop)
                    colors.isDayNight -> Modifier.background(dayNightTextBackdrop)
                    else -> Modifier.background(appBackdropBrush())
                }
            ),
        contentAlignment = Alignment.TopCenter
    ) {
    val revealedAyahs = remember(state.currentSurah?.id, state.settings.hifzHideText) {
        androidx.compose.runtime.mutableStateMapOf<Int, Boolean>()
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 780.dp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .clickable(onClick = onTapBackground)
            .testTag("text_reader_list"),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 68.dp,
            bottom = 116.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (surah != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isNight) Color(0xFF282E3A) else colors.primarySoft,
                    border = BorderStroke(1.dp, GoldAccent),
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = ArabicDiacriticsHelper.formatForScript(surah.nameArabic, activeScript),
                            style = QuranTypographyTokens.arabicListName(activeScript),
                            color = inkColor
                        )
                        Text(
                            text = surah.nameTransliteration,
                            style = QuranTypographyTokens.SectionTitle,
                            color = inkColor
                        )
                    }
                }
            }
        }

        if (showBismillah) {
            item {
                Text(
                    text = ArabicDiacriticsHelper.bismillahForScript(activeScript),
                    style = QuranTypographyTokens.quranText(state.settings.fontSize.arabicSp, activeScript),
                    color = inkColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                )
            }
        }

        if (state.settings.hifzHideText) {
            item(key = "hifz_mode_banner") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.primarySoft,
                    border = BorderStroke(0.8.dp, colors.primary.copy(alpha = 0.35f)),
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Hifz Hide Mode active — tap any ayah to reveal or hide it while reciting.",
                        style = QuranTypographyTokens.Caption,
                        color = if (isNight) Color(0xFFE5F7EE) else colors.primaryDark,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        if (state.settings.showTajweedHints) {
            item(key = "tajweed_legend_banner") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val ghunnahCol = if (isNight || colors.isDark) Color(0xFF4FD1C5) else Color(0xFF0E7C66)
                    val qalqalahCol = if (isNight || colors.isDark) Color(0xFF63B3ED) else Color(0xFF1D62A6)
                    val maddCol = if (isNight || colors.isDark) Color(0xFFF6AD55) else Color(0xFFB45309)
                    Text("• Ghunnah", style = QuranTypographyTokens.Caption, color = ghunnahCol)
                    Text("• Qalqalah", style = QuranTypographyTokens.Caption, color = qalqalahCol)
                    Text("• Madd", style = QuranTypographyTokens.Caption, color = maddCol)
                }
            }
        }

        items(state.textModeAyahs, key = { it.globalIndex }) { ayah: AyahWithTranslation ->
            val isHiddenByHifz = state.settings.hifzHideText && revealedAyahs[ayah.globalIndex] != true
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Transparent)
                    .clickable {
                        if (state.settings.hifzHideText && revealedAyahs[ayah.globalIndex] != true) {
                            revealedAyahs[ayah.globalIndex] = true
                        } else {
                            onTapAyah(ayah.globalIndex)
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 10.dp)
                    .testTag("text_ayah_${ayah.surahId}_${ayah.number}")
            ) {
                if (isHiddenByHifz) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isNight) Color(0xFF282E3A) else colors.primarySoft.copy(alpha = 0.65f),
                        border = BorderStroke(0.9.dp, colors.divider),
                        tonalElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ayah ${ayah.number} hidden",
                                style = QuranTypographyTokens.Label,
                                color = secondaryInk
                            )
                            Text(
                                text = "Tap to reveal",
                                style = QuranTypographyTokens.Caption,
                                color = colors.primary
                            )
                        }
                    }
                } else {
                    val ornamentNum = ArabicNormalizer.toArabicIndic(ayah.number)
                    val cachedOrFormatted = state.textModeScriptTexts[ayah.globalIndex]
                    val polishedArabic = remember(ayah.textUthmani, activeScript, cachedOrFormatted) {
                        cachedOrFormatted ?: ArabicDiacriticsHelper.formatForScript(ayah.textUthmani, activeScript)
                    }
                    val fullArabic = "$polishedArabic  \uFD3F$ornamentNum\uFD3E"
                    if (state.settings.showTajweedHints) {
                        val tajweedAnnotated = remember(fullArabic, isNight, colors.isDark) {
                            com.example.domain.usecase.TajweedHighlighter.buildAnnotatedText(
                                fullArabic,
                                isDark = isNight || colors.isDark
                            )
                        }
                        Text(
                            text = tajweedAnnotated,
                            style = QuranTypographyTokens.quranText(state.settings.fontSize.arabicSp, activeScript),
                            color = inkColor,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = fullArabic,
                            style = QuranTypographyTokens.quranText(state.settings.fontSize.arabicSp, activeScript),
                            color = inkColor,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (state.settings.showTranslationInTextMode &&
                        state.settings.selectedTranslationId != "none" &&
                        !ayah.translationText.isNullOrBlank()
                    ) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = ayah.translationText,
                            style = QuranTypographyTokens.translationText(state.settings.fontSize.translationSp),
                            color = secondaryInk,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            HorizontalDivider(color = colors.divider)
        }

        if (surah != null) {
            item(key = "text_surah_footer_${surah.id}") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (surah.id > 1) {
                        val prevSurah = state.allSurahs.firstOrNull { it.id == surah.id - 1 }
                        Surface(
                            onClick = { onSelectSurah(surah.id - 1) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isNight) Color(0xFF282E3A) else colors.surface,
                            border = BorderStroke(1.dp, if (isNight) Color(0xFF343C4D) else colors.divider),
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("text_prev_surah")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = stringResource(R.string.previous_surah),
                                    style = QuranTypographyTokens.Caption,
                                    color = secondaryInk
                                )
                                Text(
                                    text = prevSurah?.nameTransliteration ?: "${surah.id - 1}",
                                    style = QuranTypographyTokens.Label,
                                    color = inkColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    if (surah.id < 114) {
                        val nextSurah = state.allSurahs.firstOrNull { it.id == surah.id + 1 }
                        Surface(
                            onClick = { onSelectSurah(surah.id + 1) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isNight) Color(0xFF282E3A) else colors.surface,
                            border = BorderStroke(1.dp, if (isNight) Color(0xFF343C4D) else colors.divider),
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("text_next_surah")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = stringResource(R.string.next_surah),
                                    style = QuranTypographyTokens.Caption,
                                    color = secondaryInk
                                )
                                Text(
                                    text = nextSurah?.nameTransliteration ?: "${surah.id + 1}",
                                    style = QuranTypographyTokens.Label,
                                    color = inkColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
    }
}

internal fun computeFittedPageRect(
    containerWidth: Float,
    containerHeight: Float,
    intrinsicWidth: Float,
    intrinsicHeight: Float
): Rect {
    if (containerWidth <= 0f || containerHeight <= 0f) return Rect.Zero
    val srcW = if (intrinsicWidth.isFinite() && intrinsicWidth > 1f) intrinsicWidth else 1024f
    val srcH = if (intrinsicHeight.isFinite() && intrinsicHeight > 1f) intrinsicHeight else 1656f
    val imgScale = minOf(containerWidth / srcW, containerHeight / srcH)
    val dstW = srcW * imgScale
    val dstH = srcH * imgScale
    val left = (containerWidth - dstW) / 2f
    val top = (containerHeight - dstH) / 2f
    return Rect(left, top, left + dstW, top + dstH)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
