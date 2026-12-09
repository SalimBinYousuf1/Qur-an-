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
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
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
import com.example.data.prefs.ArabicScript
import com.example.data.prefs.ReadingMode
import com.example.data.quran.AyahBoxEntity
import com.example.data.quran.AyahEntity
import com.example.data.quran.AyahWithTranslation
import com.example.data.quran.HdPageManager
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
import com.example.ui.theme.AyahHighlightColor
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalArabicScript
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.NightOverlayColor
import com.example.ui.theme.PaperLight
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import com.example.ui.theme.ReaderNightNeutral
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@Composable
fun ReaderScreen(
    container: AppContainer,
    surahId: Int,
    ayahNumber: Int,
    page: Int,
    modeOverride: ReadingMode?,
    onBack: () -> Unit,
    onOpenSearchForSurah: (Int) -> Unit,
    onOpenAudio: (Int) -> Unit,
    onOpenTranslation: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val viewModel: ReaderViewModel = viewModel(
        factory = ReaderViewModel.Factory(container, surahId, ayahNumber, page, modeOverride)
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

    val pagerState = rememberPagerState(
        initialPage = (state.currentPage - 1).coerceIn(0, 603),
        pageCount = { 604 }
    )

    // Sync external page jumps into pager
    LaunchedEffect(state.currentPage) {
        val target = (state.currentPage - 1).coerceIn(0, 603)
        if (pagerState.currentPage != target && !pagerState.isScrollInProgress) {
            pagerState.scrollToPage(target)
        }
    }

    // Notify ViewModel when pager settles on a new page
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { zeroBased ->
                viewModel.onPageSelected(zeroBased + 1)
            }
    }

    Scaffold(
        containerColor = if (isNight) ReaderNightNeutral else Color.Transparent,
        snackbarHost = { QuranSnackbarHost(snackbarHostState) },
        modifier = Modifier
            .fillMaxSize()
            .then(if (isNight) Modifier else Modifier.background(appBackdropBrush()))
            .testTag("reader_screen")
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            // Main Reading Content
            if (state.settings.readingMode == ReadingMode.MUSHAF) {
                val isAnyZoomed = zoomedPage != null
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (isAnyZoomed) 0.dp else 6.dp)
                ) {
                    val isWideViewport = maxWidth > maxHeight
                    val isLandscapeTwoPage = state.settings.twoPageLandscape && isWideViewport
                    if (isLandscapeTwoPage) {
                        val spreadPagerState = rememberPagerState(
                            initialPage = ((state.currentPage - 1) / 2).coerceIn(0, 301),
                            pageCount = { 302 }
                        )
                        LaunchedEffect(state.currentPage) {
                            val targetSpread = ((state.currentPage - 1) / 2).coerceIn(0, 301)
                            if (spreadPagerState.currentPage != targetSpread && !spreadPagerState.isScrollInProgress) {
                                spreadPagerState.scrollToPage(targetSpread)
                            }
                        }
                        LaunchedEffect(spreadPagerState) {
                            snapshotFlow { spreadPagerState.settledPage }
                                .distinctUntilChanged()
                                .collect { spreadIdx ->
                                    val firstInSpread = spreadIdx * 2 + 1
                                    if ((state.currentPage - 1) / 2 != spreadIdx) {
                                        viewModel.onPageSelected(firstInSpread)
                                    }
                                }
                        }
                        // Force RTL on HorizontalPager so Mushaf turns pages right-to-left like Arabic/Urdu books (L-to-R drag advances forward)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            HorizontalPager(
                                state = spreadPagerState,
                                userScrollEnabled = !isAnyZoomed,
                                beyondViewportPageCount = 1,
                                modifier = Modifier.fillMaxSize()
                            ) { spreadIdx ->
                                val rightPage = (spreadIdx * 2 + 1).coerceIn(1, 604)
                                val leftPage = (rightPage + 1).coerceAtMost(604)
                                val rightBoxes = when (rightPage) {
                                    state.currentPage -> state.pageBoxes
                                    state.companionPage -> state.companionPageBoxes
                                    else -> emptyList()
                                }
                                val leftBoxes = when (leftPage) {
                                    state.currentPage -> state.pageBoxes
                                    state.companionPage -> state.companionPageBoxes
                                    else -> emptyList()
                                }
                                val rightAyahs = when (rightPage) {
                                    state.currentPage -> state.pageAyahs
                                    state.companionPage -> state.companionPageAyahs
                                    else -> emptyList()
                                }
                                val leftAyahs = when (leftPage) {
                                    state.currentPage -> state.pageAyahs
                                    state.companionPage -> state.companionPageAyahs
                                    else -> emptyList()
                                }
                                val rightScriptTexts = when (rightPage) {
                                    state.currentPage -> state.pageScriptTexts
                                    state.companionPage -> state.companionScriptTexts
                                    else -> emptyMap()
                                }
                                val leftScriptTexts = when (leftPage) {
                                    state.currentPage -> state.pageScriptTexts
                                    state.companionPage -> state.companionScriptTexts
                                    else -> emptyMap()
                                }
                                val leftIsZoomed = zoomedPage == leftPage
                                val rightIsZoomed = zoomedPage == rightPage && leftPage != rightPage
                                val spreadZoomed = leftIsZoomed || rightIsZoomed
                                val highlightedGlobal = if (audioState.isActive) audioState.currentAyahGlobalIndex else state.selectedAyah?.ayah?.globalIndex
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(vertical = if (spreadZoomed) 0.dp else 8.dp),
                                    horizontalArrangement = if (spreadZoomed) Arrangement.Center else Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                                ) {
                                    key(leftPage) {
                                        val leftModifier = when {
                                            leftIsZoomed -> Modifier.fillMaxSize()
                                            rightIsZoomed -> Modifier.width(0.dp).fillMaxHeight()
                                            else -> Modifier.weight(1f).fillMaxHeight()
                                        }
                                        MushafPageCard(
                                            page = leftPage,
                                            script = activeScript,
                                            boxes = leftBoxes,
                                            allSurahs = state.allSurahs,
                                            initialAyahs = leftAyahs,
                                            initialScriptTexts = leftScriptTexts,
                                            onLoadScriptPage = { p, s -> viewModel.loadScriptPageData(p, s) },
                                            highlightedAyahGlobal = highlightedGlobal,
                                            isNight = isNight,
                                            isArabicUi = isArabic,
                                            hdPageManager = container.hdPageManager,
                                            onToggleBars = { viewModel.toggleBars() },
                                            onTapPageNormalized = { nx, ny ->
                                                if (!viewModel.selectAyahByTapOnPage(leftPage, nx, ny)) {
                                                    viewModel.toggleBars()
                                                }
                                            },
                                            onLongPressNormalized = { nx, ny ->
                                                viewModel.selectAyahByTapOnPage(leftPage, nx, ny)
                                            },
                                            onSelectAyah = { viewModel.selectAyah(it) },
                                            onZoomStateChanged = { zoomed ->
                                                if (zoomed) zoomedPage = leftPage
                                                else if (zoomedPage == leftPage) zoomedPage = null
                                            },
                                            modifier = leftModifier
                                        )
                                    }
                                    if (leftPage != rightPage) {
                                        key(rightPage) {
                                            val rightModifier = when {
                                                rightIsZoomed -> Modifier.fillMaxSize()
                                                leftIsZoomed -> Modifier.width(0.dp).fillMaxHeight()
                                                else -> Modifier.weight(1f).fillMaxHeight()
                                            }
                                            MushafPageCard(
                                                page = rightPage,
                                                script = activeScript,
                                                boxes = rightBoxes,
                                                allSurahs = state.allSurahs,
                                                initialAyahs = rightAyahs,
                                                initialScriptTexts = rightScriptTexts,
                                                onLoadScriptPage = { p, s -> viewModel.loadScriptPageData(p, s) },
                                                highlightedAyahGlobal = highlightedGlobal,
                                                isNight = isNight,
                                                isArabicUi = isArabic,
                                                hdPageManager = container.hdPageManager,
                                                onToggleBars = { viewModel.toggleBars() },
                                                onTapPageNormalized = { nx, ny ->
                                                    if (!viewModel.selectAyahByTapOnPage(rightPage, nx, ny)) {
                                                        viewModel.toggleBars()
                                                    }
                                                },
                                                onLongPressNormalized = { nx, ny ->
                                                    viewModel.selectAyahByTapOnPage(rightPage, nx, ny)
                                                },
                                                onSelectAyah = { viewModel.selectAyah(it) },
                                                onZoomStateChanged = { zoomed ->
                                                    if (zoomed) zoomedPage = rightPage
                                                    else if (zoomedPage == rightPage) zoomedPage = null
                                                },
                                                modifier = rightModifier
                                            )
                                        }
                                    }
                                }
                                }
                            }
                        }
                    } else {
                        // Force RTL on HorizontalPager so dragging Left-to-Right advances to next Mushaf page (Arabic/Urdu reading flow)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            HorizontalPager(
                                state = pagerState,
                                userScrollEnabled = !isAnyZoomed,
                                beyondViewportPageCount = 1,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("mushaf_pager")
                            ) { index ->
                                val pg = index + 1
                                val boxes = if (pg == state.currentPage) state.pageBoxes else emptyList()
                                val initialAyahs = if (pg == state.currentPage) state.pageAyahs else emptyList()
                                val initialScripts = if (pg == state.currentPage) state.pageScriptTexts else emptyMap()
                                val highlighted = when {
                                    state.selectedAyah?.ayah?.page == pg -> state.selectedAyah?.ayah?.globalIndex
                                    audioState.isActive -> audioState.currentAyahGlobalIndex
                                    else -> null
                                }
                                val pageIsZoomed = zoomedPage == pg
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(
                                            horizontal = if (pageIsZoomed) 0.dp else 2.dp,
                                            vertical = if (pageIsZoomed) 0.dp else 6.dp
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val pageCardModifier = when {
                                        pageIsZoomed -> Modifier.fillMaxSize()
                                        isWideViewport -> Modifier.fillMaxHeight()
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
                                        highlightedAyahGlobal = highlighted,
                                        isNight = isNight,
                                        isArabicUi = isArabic,
                                        hdPageManager = container.hdPageManager,
                                        onToggleBars = { viewModel.toggleBars() },
                                        onTapPageNormalized = { nx, ny ->
                                            if (!viewModel.selectAyahByTap(nx, ny)) {
                                                viewModel.toggleBars()
                                            }
                                        },
                                        onLongPressNormalized = { nx, ny ->
                                            viewModel.selectAyahByTap(nx, ny)
                                        },
                                        onSelectAyah = { viewModel.selectAyah(it) },
                                        onZoomStateChanged = { zoomed ->
                                            if (zoomed) zoomedPage = pg
                                            else if (zoomedPage == pg) zoomedPage = null
                                        },
                                        modifier = pageCardModifier
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Text Mode Reader (Section 8.5.1)
                TextModeReaderContent(
                    state = state,
                    highlightedAyahGlobal = if (audioState.isActive) audioState.currentAyahGlobalIndex else state.selectedAyah?.ayah?.globalIndex,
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
                targetValue = if (state.isFocusLocked) 16.dp else 92.dp,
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
                        if (selectedPage in 1..604) {
                            viewModel.onPageSelected(selectedPage)
                        }
                    },
                    isNight = isNight,
                    isArabic = isArabic
                )
            }

            // Floating Unlock button when Focus Lock hides the top header & bottom tabs
            AnimatedVisibility(
                visible = state.isFocusLocked,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 8.dp, end = 12.dp)
            ) {
                val redLockColor = if (isNight || colors.isDark) Color(0xFFFF5252) else Color(0xFFE53935)
                CircleIconButton(
                    icon = Icons.Outlined.Lock,
                    contentDescription = stringResource(R.string.reader_unlock_focus),
                    onClick = { viewModel.setFocusLocked(false) },
                    containerColor = barBg.copy(alpha = 0.94f),
                    iconTint = redLockColor,
                    borderColor = redLockColor.copy(alpha = 0.72f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("reader_unlock_button")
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
                            icon = Icons.AutoMirrored.Outlined.ArrowBack,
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
                                text = stringResource(R.string.page_of_604, state.currentPage, state.currentJuz),
                                style = QuranTypographyTokens.Caption,
                                color = barSubText,
                                maxLines = 1
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CircleIconButton(
                                icon = if (state.isPageBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = stringResource(R.string.sheet_bookmark),
                                onClick = { viewModel.togglePageBookmark() },
                                containerColor = barBg,
                                iconTint = if (state.isPageBookmarked) colors.primary else barText,
                                borderColor = barDivider,
                                modifier = Modifier.testTag("reader_bookmark_button")
                            )
                            CircleIconButton(
                                icon = Icons.Outlined.MoreVert,
                                contentDescription = stringResource(R.string.reader_more),
                                onClick = { viewModel.setShowReaderSheet(true) },
                                containerColor = barBg,
                                iconTint = barText,
                                borderColor = barDivider,
                                modifier = Modifier.testTag("reader_more_button")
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
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                val dockFill = barBg
                val isNeuDock = !colors.isRainGlass && !colors.isClassic && !isNight
                val dockBorderStroke = when {
                    isNight -> BorderStroke(0.85.dp, barDivider)
                    colors.isRainGlass -> BorderStroke(0.85.dp, Color(0x528BB8F0))
                    colors.isClassic -> BorderStroke(0.85.dp, colors.divider)
                    else -> neumorphicBevelBorder(isDark = colors.isDark, width = 1.dp)
                }
                Box(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .then(
                            if ((colors.isRainGlass || colors.isClassic) && !isNight) {
                                Modifier
                            } else {
                                Modifier.neumorphicExtruded(
                                    cornerRadius = 28.dp,
                                    isDark = isNight || colors.isDark,
                                    offset = 4.5.dp,
                                    blurRadius = 8.5.dp
                                )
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
                            .testTag("reader_bottom_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    when {
                                        isNeuDock -> Modifier.background(neumorphicFaceBrush(colors, dockFill))
                                        colors.isRainGlass && !isNight -> Modifier
                                        else -> Modifier.background(dockFill)
                                    }
                                )
                                .height(70.dp)
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ReaderBottomAction(
                                icon = Icons.Outlined.ScreenRotation,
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
                                icon = Icons.Outlined.LockOpen,
                                label = stringResource(R.string.reader_lock_short),
                                tint = colors.primary,
                                onClick = { viewModel.setFocusLocked(true) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reader_lock_button")
                            )
                            ReaderBottomAction(
                                icon = Icons.Outlined.Search,
                                label = stringResource(R.string.reader_search),
                                tint = barText,
                                onClick = { onOpenSearchForSurah(state.currentSurah?.id ?: 1) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reader_search_button")
                            )

                            // Center 56dp solid emerald Play/Pause circle
                            val isAudioPlaying = audioState.isActive && audioState.isPlaying
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 2.dp)
                                    .size(QuranDimens.PlayButtonSize)
                                    .quranOuterShadow(cornerRadius = 28.dp, isDark = isNight, alpha = 0.16f)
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
                                icon = Icons.Outlined.GridView,
                                label = stringResource(R.string.reader_go_to),
                                tint = barText,
                                onClick = { viewModel.setShowGoToPage(true) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reader_go_to_button")
                            )
                            ReaderBottomAction(
                                icon = Icons.Outlined.MoreHoriz,
                                label = stringResource(R.string.reader_more),
                                tint = barText,
                                onClick = { viewModel.setShowReaderSheet(true) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reader_bottom_more_button")
                            )
                        }
                    }
                }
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
            onSelectArabicScript = { viewModel.setArabicScript(it) }
        )
    }

    // Ayah Action Sheet
    state.selectedAyah?.let { sel ->
        val displayArabic = state.pageScriptTexts[sel.ayah.globalIndex]
            ?: state.companionScriptTexts[sel.ayah.globalIndex]
            ?: ArabicDiacriticsHelper.formatForScript(sel.ayah.textUthmani, activeScript)
        AyahActionBottomSheet(
            info = sel,
            displayArabicText = displayArabic,
            isNightMode = isNight,
            onDismiss = { viewModel.dismissSelectedAyah() },
            onPlayFromHere = {
                viewModel.dismissSelectedAyah()
                viewModel.playFromAyah(sel.ayah) { needsDownloadSurah ->
                    onOpenAudio(needsDownloadSurah)
                }
            },
            onToggleBookmark = { viewModel.toggleSelectedAyahBookmark() },
            onEditNote = { viewModel.openNoteEditorForSelectedOrPage() },
            onOpenTafsir = { viewModel.openTafsir(sel.ayah) },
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
        TafsirBottomSheet(
            state = tafsirState,
            isNightMode = isNight,
            onSelectEdition = { id -> viewModel.switchTafsirEdition(id) },
            onNavigateAyah = { delta -> viewModel.navigateTafsirAyah(delta) },
            onDownloadOffline = { viewModel.downloadSelectedTafsirOffline() },
            onCancelDownload = { viewModel.cancelTafsirDownload() },
            onRetry = { viewModel.retryTafsirLoad() },
            onDismiss = { viewModel.dismissTafsir() }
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
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(21.dp)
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
    isNight: Boolean,
    isArabicUi: Boolean,
    hdPageManager: HdPageManager,
    onToggleBars: () -> Unit,
    onTapPageNormalized: (Float, Float) -> Unit,
    onLongPressNormalized: (Float, Float) -> Unit,
    onSelectAyah: (AyahEntity) -> Unit,
    onZoomStateChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hdVersion by hdPageManager.cachedVersion.collectAsStateWithLifecycle()
    val surahMap = remember(allSurahs) { allSurahs.associateBy { it.id } }
    val hdFile = remember(page, hdVersion, script) {
        hdPageManager.cachedFileOrNull(page, script)
    }
    val scriptHdBoxes = remember(page, hdVersion, script) {
        if (script != ArabicScript.UTHMANI) hdPageManager.cachedBoxesOrNull(page, script) else null
    }
    val assetUri = "file:///android_asset/pages/page${page.toString().padStart(3, '0')}.png"
    var scale by remember(page, script) { mutableFloatStateOf(1f) }
    var offset by remember(page, script) { mutableStateOf(Offset.Zero) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var retryTick by remember(page) { mutableStateOf(0) }

    val isZoomed = scale > 1.02f
    LaunchedEffect(isZoomed) {
        onZoomStateChanged(isZoomed)
    }

    LaunchedEffect(page, script, surahMap) {
        if (script == ArabicScript.UTHMANI) {
            hdPageManager.ensurePageAndPrefetch(page)
        } else if (surahMap.isNotEmpty()) {
            hdPageManager.ensureScriptPageAndPrefetch(
                page = page,
                script = script,
                surahMap = surahMap,
                fetchPageData = onLoadScriptPage
            )
        }
    }

    val scriptPageData by produceState(
        initialValue = initialAyahs to initialScriptTexts,
        page, script, initialAyahs, initialScriptTexts
    ) {
        if (script != ArabicScript.UTHMANI) {
            value = if (initialAyahs.isNotEmpty() && initialScriptTexts.isNotEmpty()) {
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

    val outerPaperColor = when {
        script != ArabicScript.UTHMANI && isNight -> Color(0xFF1A1E26)
        isNight && isZoomed -> ReaderNightNeutral
        else -> PaperLight
    }
    val frameModifier = if (isZoomed) {
        Modifier.fillMaxSize()
    } else {
        Modifier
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

    val usingScriptHdPng = script != ArabicScript.UTHMANI && hdFile != null && scriptHdBoxes != null

    Box(
        modifier = modifier
            .then(frameModifier)
            .clipToBounds()
            .background(outerPaperColor)
            .onSizeChanged { boxSize = it }
            .pointerInput(page, script, usingScriptHdPng) {
                detectTapGestures(
                    onTap = { tapOffset ->
                        if (boxSize.width > 0 && boxSize.height > 0) {
                            val localUnscaled = toUnscaledOffset(tapOffset)
                            if (script == ArabicScript.UTHMANI || usingScriptHdPng) {
                                val nx = (localUnscaled.x / boxSize.width.toFloat()).coerceIn(0f, 1f)
                                val ny = (localUnscaled.y / boxSize.height.toFloat()).coerceIn(0f, 1f)
                                onTapPageNormalized(nx, ny)
                            } else {
                                val hitAyah = hitTester.findAyahAtRootOffset(localUnscaled)
                                if (hitAyah != null) {
                                    onSelectAyah(hitAyah)
                                } else {
                                    onToggleBars()
                                }
                            }
                        } else {
                            onToggleBars()
                        }
                    },
                    onDoubleTap = {
                        if (scale > 1.02f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.2f
                        }
                    },
                    onLongPress = { tapOffset ->
                        if (boxSize.width > 0 && boxSize.height > 0) {
                            val localUnscaled = toUnscaledOffset(tapOffset)
                            if (script == ArabicScript.UTHMANI || usingScriptHdPng) {
                                val nx = (localUnscaled.x / boxSize.width.toFloat()).coerceIn(0f, 1f)
                                val ny = (localUnscaled.y / boxSize.height.toFloat()).coerceIn(0f, 1f)
                                onLongPressNormalized(nx, ny)
                            } else {
                                hitTester.findAyahAtRootOffset(localUnscaled)?.let(onSelectAyah)
                            }
                        }
                    }
                )
            }
            .pointerInput(page, script) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pointerCount = event.changes.count { it.pressed }
                        if (pointerCount >= 2 || scale > 1.02f) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val newScale = (scale * zoomChange).coerceIn(1f, 4f)
                            if (newScale > 1.02f) {
                                scale = newScale
                                val maxOffsetX = (boxSize.width * (newScale - 1f)) / 2f
                                val maxOffsetY = (boxSize.height * (newScale - 1f)) / 2f
                                offset = Offset(
                                    x = (offset.x + panChange.x).coerceIn(-maxOffsetX, maxOffsetX),
                                    y = (offset.y + panChange.y).coerceIn(-maxOffsetY, maxOffsetY)
                                )
                                event.changes.forEach { it.consume() }
                            } else {
                                scale = 1f
                                offset = Offset.Zero
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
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
            if (script == ArabicScript.UTHMANI || usingScriptHdPng) {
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
                val activePainter = when {
                    hdPainter != null && (script != ArabicScript.UTHMANI || hdPainter.state is AsyncImagePainter.State.Success) -> hdPainter
                    assetPainter != null -> assetPainter
                    else -> hdPainter
                }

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

                // Ayah highlight overlay from verified or script HD ayah_box coordinates
                val effectiveBoxes = if (script == ArabicScript.UTHMANI) boxes else (scriptHdBoxes ?: emptyList())
                if (highlightedAyahGlobal != null && effectiveBoxes.isNotEmpty()) {
                    val activeBoxes = effectiveBoxes.filter { it.ayahGlobalIndex == highlightedAyahGlobal }
                    if (activeBoxes.isNotEmpty()) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            activeBoxes.forEach { box ->
                                drawRect(
                                    color = AyahHighlightColor,
                                    topLeft = Offset(box.x * size.width, box.y * size.height),
                                    size = Size(box.width * size.width, box.height * size.height)
                                )
                            }
                        }
                    }
                }

                // Night mode dims the page with NightOverlay without inverting calligraphy
                if (isNight) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(NightOverlayColor)
                    )
                }
            } else {
                val (pageAyahs, pageScripts) = scriptPageData
                if (pageAyahs.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(strokeWidth = 2.dp)
                    }
                } else {
                    VectorScriptMushafPage(
                        page = page,
                        script = script,
                        ayahs = pageAyahs,
                        scriptTexts = pageScripts,
                        allSurahs = allSurahs,
                        highlightedAyahGlobal = highlightedAyahGlobal,
                        isNight = isNight,
                        isArabicUi = isArabicUi,
                        hitTester = hitTester,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun TextModeReaderContent(
    state: ReaderUiState,
    highlightedAyahGlobal: Int?,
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
    Box(
        modifier = modifier
            .then(
                when {
                    isNight -> Modifier.background(paperBg)
                    colors.isRainGlass -> Modifier.background(rainTextBackdrop)
                    else -> Modifier.background(appBackdropBrush())
                }
            ),
        contentAlignment = Alignment.TopCenter
    ) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 780.dp)
            .clickable(onClick = onTapBackground)
            .testTag("text_reader_list"),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 84.dp,
            bottom = 104.dp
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

        items(state.textModeAyahs, key = { it.globalIndex }) { ayah: AyahWithTranslation ->
            val isHighlighted = ayah.globalIndex == highlightedAyahGlobal
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isHighlighted) AyahHighlightColor else Color.Transparent)
                    .clickable { onTapAyah(ayah.globalIndex) }
                    .padding(horizontal = 8.dp, vertical = 10.dp)
                    .testTag("text_ayah_${ayah.surahId}_${ayah.number}")
            ) {
                val ornamentNum = ArabicNormalizer.toArabicIndic(ayah.number)
                val cachedOrFormatted = state.textModeScriptTexts[ayah.globalIndex]
                val polishedArabic = remember(ayah.textUthmani, activeScript, cachedOrFormatted) {
                    cachedOrFormatted ?: ArabicDiacriticsHelper.formatForScript(ayah.textUthmani, activeScript)
                }
                Text(
                    text = "$polishedArabic  \uFD3F$ornamentNum\uFD3E",
                    style = QuranTypographyTokens.quranText(state.settings.fontSize.arabicSp, activeScript),
                    color = inkColor,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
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

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
