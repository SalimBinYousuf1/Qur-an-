package com.example.feature.home

import android.Manifest
import android.text.format.DateFormat as AndroidDateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription as semanticsContentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.AppContainer
import com.example.R
import com.example.data.hadith.BundledHadithSeed
import com.example.data.hadith.HadithBook
import com.example.data.hadith.HadithEntry
import com.example.data.prefs.ArabicScript
import com.example.data.prefs.UnifiedTheme
import com.example.data.prefs.UserSettings
import com.example.data.quran.IndoPakPageCatalog
import com.example.data.quran.SurahEntity
import com.example.data.user.ProgressEntity
import com.example.domain.usecase.ArabicDiacriticsHelper
import com.example.domain.usecase.AsrMethod
import com.example.domain.usecase.CalculationMethod
import com.example.domain.usecase.PrayerTimesCalculator
import com.example.domain.usecase.VerseOfTheDay
import com.example.feature.hadith.hadithBookCoverRes
import com.example.feature.qibla.CityPickerDialog
import com.example.feature.qibla.DetailedSalahTimesSheet
import com.example.feature.qibla.PrayerTimesCard
import java.time.LocalDate
import java.time.LocalTime
import com.example.ui.components.CircleIconButton
import com.example.ui.components.FormationIconKind
import com.example.ui.components.FormationMotionIcon
import com.example.ui.components.FormationMotionMath
import com.example.ui.components.LocalBottomChromePadding
import com.example.ui.components.QuranCard
import com.example.ui.components.QuranOpaqueDialog
import com.example.ui.components.SurahRow
import com.example.ui.components.appBackdropBrush
import com.example.ui.components.neumorphicBevelBorder
import com.example.ui.components.neumorphicExtruded
import com.example.ui.components.neumorphicFaceBrush
import com.example.ui.components.neumorphicInset
import com.example.ui.components.neumorphicRecessedColor
import com.example.ui.components.quranOuterShadow
import com.example.ui.components.rememberFormationCycleProgress
import com.example.ui.theme.LocalArabicScript
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import com.example.ui.theme.nextUnifiedThemeOnSwipeLeft
import com.example.ui.theme.prevUnifiedThemeOnSwipeRight
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val surahs: List<SurahEntity> = emptyList(),
    val progress: ProgressEntity? = null,
    val continueSurah: SurahEntity? = null,
    val continueJuz: Int = 1,
    val isContinueAudioDownloaded: Boolean = false,
    val settings: UserSettings = UserSettings()
)

class HomeViewModel(private val container: AppContainer) : ViewModel() {
    val uiState: StateFlow<HomeUiState> = combine(
        container.quranRepository.observeAllSurahs(),
        container.userRepository.observeProgress(),
        container.preferences.settings,
        container.downloadRepository.observeAudioDownloads()
    ) { surahs, progress, settings, _ ->
        val surahId = progress?.lastSurahId ?: 1
        val surah = surahs.firstOrNull { it.id == surahId } ?: surahs.firstOrNull()
        val pageNum = progress?.lastPage ?: 1
        val page = container.quranRepository.getPage(pageNum)
        val audioReady = container.downloadRepository.isSurahDownloaded(settings.selectedReciterId, surahId)
        HomeUiState(
            surahs = surahs,
            progress = progress,
            continueSurah = surah,
            continueJuz = page?.juz ?: 1,
            isContinueAudioDownloaded = audioReady,
            settings = settings
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    fun onContinuePlayOrOpen(onOpenPage: (Int, Int) -> Unit) {
        viewModelScope.launch {
            val state = uiState.value
            val surahId = state.progress?.lastSurahId ?: 1
            val page = state.progress?.lastPage ?: 1
            val played = container.audioController.playSurah(surahId, 1)
            if (!played) {
                onOpenPage(surahId, page)
            }
        }
    }

    fun stepUnifiedTheme(
        forward: Boolean,
        isSystemDark: Boolean,
        onApplied: (UnifiedTheme) -> Unit
    ) {
        val current = uiState.value.settings.resolveUnifiedTheme(isSystemDark)
        val next = if (forward) {
            nextUnifiedThemeOnSwipeLeft(current)
        } else {
            prevUnifiedThemeOnSwipeRight(current)
        }
        viewModelScope.launch {
            container.preferences.setUnifiedTheme(next)
            onApplied(next)
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = HomeViewModel(container) as T
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    container: AppContainer,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenReader: (surahId: Int, ayah: Int, page: Int) -> Unit,
    onOpenAyahOfDay: (surahId: Int, ayah: Int, page: Int) -> Unit = onOpenReader,
    onOpenQuranTab: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenDownloads: () -> Unit = {},
    onOpenHadith: (bookId: String?, hadithNumber: Int?) -> Unit = { _, _ -> },
    onOpenMore: () -> Unit,
    onScrollStateChanged: (Boolean) -> Unit = {},
    scrollToTopSignal: Int = 0
) {
    val viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory(container))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val audioState by container.audioController.state.collectAsStateWithLifecycle()
    val colors = LocalQuranColors.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isArabic = state.settings.language == "ar"
    val systemDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val surahListState = rememberLazyListState()

    var showOpenTooltip by remember { mutableStateOf(false) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    var nowTime by remember { mutableStateOf(LocalTime.now()) }
    var showCityPicker by remember { mutableStateOf(false) }
    var showDetailedPrayerTimes by remember { mutableStateOf(false) }
    var showSurahSearch by remember { mutableStateOf(false) }
    var surahSearchQuery by remember { mutableStateOf("") }
    val filteredSurahs by remember(state.surahs, surahSearchQuery) {
        derivedStateOf {
            val q = surahSearchQuery.trim()
            if (q.isEmpty()) {
                state.surahs
            } else {
                val lower = q.lowercase()
                state.surahs.filter { s ->
                    s.id.toString() == q ||
                        s.id.toString().startsWith(q) ||
                        s.nameTransliteration.lowercase().contains(lower) ||
                        s.nameEnglish.lowercase().contains(lower) ||
                        s.nameArabic.contains(q)
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                today = LocalDate.now()
                nowTime = LocalTime.now()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            today = LocalDate.now()
            nowTime = LocalTime.now()
        }
    }

    val homeLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch {
                val coords = container.locationSource.getCurrentCoordinates()
                if (coords != null) {
                    val nearest = container.quranRepository.findNearestCity(coords.latitude, coords.longitude)
                    val label = nearest?.let { "Near ${it.name}" } ?: "Current Location"
                    container.preferences.setCity(
                        cityId = -1,
                        cityName = label,
                        lat = coords.latitude,
                        lon = coords.longitude,
                        timezone = coords.timezoneId,
                        usingDeviceLocation = true
                    )
                }
            }
        }
    }

    val prayerTimes = remember(
        today,
        state.settings.selectedLat,
        state.settings.selectedLon,
        state.settings.selectedTimezone,
        state.settings.calculationMethod,
        state.settings.asrMethod
    ) {
        PrayerTimesCalculator.calculate(
            date = today,
            latitude = state.settings.selectedLat,
            longitude = state.settings.selectedLon,
            timezoneId = state.settings.selectedTimezone,
            method = CalculationMethod.fromId(state.settings.calculationMethod),
            asrMethod = AsrMethod.fromId(state.settings.asrMethod)
        )
    }
    val nextPrayer = remember(prayerTimes, nowTime) {
        PrayerTimesCalculator.currentOrNextPrayer(prayerTimes, nowTime)
    }
    val use24Hour = remember(context) { AndroidDateFormat.is24HourFormat(context) }

    // Automatic 12-hour rotation for Hadith reflection
    var reflectionBucket by remember { mutableLongStateOf(VerseOfTheDay.bucketFor12Hours()) }
    var reflectionHadith by remember { mutableStateOf<HadithEntry?>(null) }
    var reflectionHadithBook by remember { mutableStateOf<HadithBook?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            val now = System.currentTimeMillis()
            val currentBucket = VerseOfTheDay.bucketFor12Hours(now)
            if (currentBucket != reflectionBucket) {
                reflectionBucket = currentBucket
            }
            val waitMs = VerseOfTheDay.millisUntilNext12HourRotation(now).coerceAtMost(60_000L)
            delay(waitMs)
        }
    }

    LaunchedEffect(reflectionBucket) {
        val hIdx = VerseOfTheDay.hadithIndexFor12HourBucket(
            bucket = reflectionBucket,
            poolSize = BundledHadithSeed.starterHadiths.size
        )
        val hadith = container.hadithRepository.getHadithFor12HourIndex(hIdx)
        reflectionHadith = hadith
        reflectionHadithBook = container.hadithRepository.getBook(hadith.bookId)
    }

    val showScrollToTop by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 ||
                listState.firstVisibleItemScrollOffset > 80 ||
                surahListState.firstVisibleItemIndex > 0 ||
                surahListState.firstVisibleItemScrollOffset > 20
        }
    }
    LaunchedEffect(showScrollToTop) {
        onScrollStateChanged(showScrollToTop)
    }
    var lastScrollSignal by remember { mutableIntStateOf(scrollToTopSignal) }
    LaunchedEffect(scrollToTopSignal) {
        if (scrollToTopSignal > lastScrollSignal) {
            lastScrollSignal = scrollToTopSignal
            // Reset the inner Surah list back to Surah Al-Fatihah (index 0, offset 0) reliably
            // before scrolling the outer Home screen to top (which can uncompose the inner list).
            if (surahListState.firstVisibleItemIndex > 0 || surahListState.firstVisibleItemScrollOffset > 0) {
                surahListState.scrollToItem(0, 0)
            }
            if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
                listState.animateScrollToItem(0, 0)
            }
            // Extra safeguard: ensure inner Surah list sits strictly at Surah Al-Fatihah.
            if (surahListState.firstVisibleItemIndex > 0 || surahListState.firstVisibleItemScrollOffset > 0) {
                surahListState.scrollToItem(0, 0)
            }
        } else {
            lastScrollSignal = scrollToTopSignal
        }
    }
    val swipeThresholdPx = remember(density) { with(density) { 64.dp.toPx() } }
    val statusBarTopPx = WindowInsets.statusBars.getTop(density)
    val surahTopSnapPx = remember(statusBarTopPx, density) {
        statusBarTopPx + with(density) { 8.dp.toPx() }.toInt()
    }
    val surahNestedScrollConnection = remember(listState, surahListState, surahTopSnapPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f) {
                    // Scroll outer Home list first until the Surah container hits the header/top.
                    val containerItem = listState.layoutInfo.visibleItemsInfo
                        .firstOrNull { it.key == "surah_list_container" }
                    val distanceToHeader = if (containerItem != null) {
                        containerItem.offset - surahTopSnapPx
                    } else {
                        Int.MAX_VALUE
                    }
                    if (distanceToHeader > 0 && listState.canScrollForward) {
                        val wantedOuter = (-available.y).coerceAtMost(distanceToHeader.toFloat())
                        val consumedOuter = listState.dispatchRawDelta(wantedOuter)
                        if (consumedOuter > 0f) {
                            return Offset(0f, -consumedOuter)
                        }
                    }
                }
                return Offset.Zero
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackdropBrush())
            .pointerInput(systemDark) {
                var cumulativeDragX = 0f
                var triggeredForGesture = false
                detectHorizontalDragGestures(
                    onDragStart = {
                        cumulativeDragX = 0f
                        triggeredForGesture = false
                    },
                    onDragEnd = {
                        cumulativeDragX = 0f
                        triggeredForGesture = false
                    },
                    onDragCancel = {
                        cumulativeDragX = 0f
                        triggeredForGesture = false
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        if (!triggeredForGesture) {
                            cumulativeDragX += dragAmount
                            if (cumulativeDragX <= -swipeThresholdPx) {
                                triggeredForGesture = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.stepUnifiedTheme(forward = true, isSystemDark = systemDark) { }
                            } else if (cumulativeDragX >= swipeThresholdPx) {
                                triggeredForGesture = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.stepUnifiedTheme(forward = false, isSystemDark = systemDark) { }
                            }
                        }
                    }
                )
            }
            .testTag("home_screen")
    ) {
        val columnCount = when {
            maxWidth >= 900.dp -> 3
            maxWidth >= 600.dp -> 2
            else -> 1
        }
        val horizontalPad = if (maxWidth < 360.dp) 14.dp else QuranDimens.ScreenHorizontalPadding
        val bottomChromePad = LocalBottomChromePadding.current

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 24.dp + bottomChromePad)
        ) {
            item(key = "home_header") {
                // Header band (dissolved mosque sky on Light/Dark; clean open atmospheric sky on Rain Glass & Day/Night)
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (!colors.isAtmospheric) {
                        Image(
                            painter = painterResource(R.drawable.img_mosque_sky_header),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alpha = if (colors.isDark) 0.16f else 0.24f,
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                .drawWithContent {
                                    drawContent()
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            0.0f to Color.Black,
                                            0.55f to Color.Black.copy(alpha = 0.65f),
                                            1.0f to Color.Transparent
                                        ),
                                        blendMode = BlendMode.DstIn
                                    )
                                }
                        )
                    }

                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .statusBarsPadding()
                                .padding(horizontal = horizontalPad)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(QuranDimens.TopBarHeight),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ic_quran_app_logo),
                                    contentDescription = stringResource(R.string.app_name),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(QuranDimens.IconCircleSize)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CircleIconButton(
                                        icon = Icons.Outlined.Search,
                                        contentDescription = stringResource(R.string.reader_search),
                                        onClick = onOpenSearch,
                                        formationKind = if (state.settings.useSimpleQuickIcons) null else FormationIconKind.SEARCH,
                                        phaseOffsetMs = 0,
                                        modifier = Modifier.testTag("home_search_button")
                                    )
                                    CircleIconButton(
                                        icon = Icons.Outlined.Settings,
                                        contentDescription = stringResource(R.string.settings_title),
                                        onClick = onOpenSettings,
                                        formationKind = if (state.settings.useSimpleQuickIcons) null else FormationIconKind.SETTINGS,
                                        phaseOffsetMs = 360,
                                        modifier = Modifier.testTag("home_settings_button")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.greeting_title),
                                style = QuranTypographyTokens.Greeting,
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.greeting_subtitle),
                                style = QuranTypographyTokens.Body,
                                color = colors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }
            }

            // Continue reading card
            item(key = "continue_reading") {
                val hasProgress = state.progress != null
                val savedPage = state.progress?.lastPage ?: 1
                val savedSurah = state.continueSurah
                val activeScript = LocalArabicScript.current
                val surahTitle = if (savedSurah != null) {
                    if (isArabic) {
                        val rawAr = ArabicDiacriticsHelper.formatForScript(savedSurah.nameArabic, activeScript)
                        if (rawAr.startsWith("سورة") || rawAr.startsWith("سُورَة")) rawAr else "سورة $rawAr"
                    } else {
                        val rawEn = savedSurah.nameTransliteration.trim()
                        if (rawEn.startsWith("Surah ", ignoreCase = true)) rawEn else "Surah $rawEn"
                    }
                } else {
                    if (isArabic) "سورة الفاتحة" else "Surah Al-Fatiha"
                }

                val isNeu = colors.isNeumorphic
                val cardBorder = when {
                    colors.isRainGlass -> BorderStroke(0.95.dp, Color(0x528BB8F0))
                    colors.isDayNight -> BorderStroke(0.95.dp, colors.divider)
                    isNeu -> neumorphicBevelBorder(isDark = colors.isDark, width = 1.dp)
                    else -> BorderStroke(0.95.dp, colors.divider)
                }
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                            .padding(horizontal = horizontalPad)
                            .padding(top = 12.dp)
                            .then(
                                if (isNeu) {
                                    Modifier.neumorphicExtruded(
                                        cornerRadius = 20.dp,
                                        isDark = colors.isDark,
                                        offset = 4.dp,
                                        blurRadius = 7.dp
                                    )
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 74.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    onOpenReader(savedSurah?.id ?: 1, 1, savedPage)
                                }
                                .testTag("continue_reading_card"),
                            shape = RoundedCornerShape(20.dp),
                            color = colors.surface,
                            contentColor = colors.textPrimary,
                            border = cardBorder,
                            shadowElevation = if (colors.isClassic) 1.dp else 0.dp,
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        when {
                                            isNeu -> Modifier.background(neumorphicFaceBrush(colors))
                                            !colors.isAtmospheric -> Modifier.background(colors.surface)
                                            else -> Modifier
                                        }
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val calligraphySurahName = remember(savedSurah?.nameArabic, activeScript) {
                                    val raw = savedSurah?.nameArabic?.takeIf { it.isNotBlank() } ?: "الفاتحة"
                                    ArabicDiacriticsHelper.formatForScript(raw, activeScript)
                                }
                                val calligraphyFontSize = when {
                                    calligraphySurahName.length >= 12 -> 16.sp
                                    calligraphySurahName.length >= 8 -> 18.sp
                                    else -> 20.sp
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.primary.copy(alpha = if (colors.isDark) 0.14f else 0.08f),
                                    border = BorderStroke(0.9.dp, colors.primary.copy(alpha = if (colors.isDark) 0.34f else 0.24f)),
                                    tonalElevation = 0.dp,
                                    shadowElevation = 0.dp,
                                    modifier = Modifier
                                        .widthIn(min = 66.dp, max = 94.dp)
                                        .height(48.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = calligraphySurahName,
                                            style = QuranTypographyTokens.calligraphy(activeScript).copy(
                                                fontSize = calligraphyFontSize,
                                                lineHeight = (calligraphyFontSize.value * 1.4f).sp
                                            ),
                                            color = colors.primary,
                                            maxLines = 1,
                                            softWrap = false,
                                            textAlign = TextAlign.Center,
                                            overflow = TextOverflow.Clip
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (hasProgress) surahTitle else stringResource(R.string.start_reading),
                                        style = QuranTypographyTokens.SectionTitle,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    val continueScript = LocalArabicScript.current
                                    val totalContinuePages = IndoPakPageCatalog.maxDisplayPageFor(continueScript)
                                    val displaySavedPage = if (continueScript == ArabicScript.INDOPAK) {
                                        IndoPakPageCatalog.displayPageNumber(
                                            IndoPakPageCatalog.uthmaniToIndoPakPage(
                                                uthmaniPage = savedPage,
                                                surahIdHint = savedSurah?.id,
                                                juzHint = state.continueJuz
                                            ),
                                            continueScript
                                        )
                                    } else {
                                        savedPage
                                    }
                                    val displayStartPage = IndoPakPageCatalog.minDisplayPageFor(continueScript)
                                    Text(
                                        text = if (hasProgress) {
                                            stringResource(R.string.page_of_total, displaySavedPage, totalContinuePages, state.continueJuz)
                                        } else {
                                            "$surahTitle • ${stringResource(R.string.page_of_total, displayStartPage, totalContinuePages, 1)}"
                                        },
                                        style = QuranTypographyTokens.Caption,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (showOpenTooltip) {
                                        Text(
                                            text = stringResource(R.string.open_reading),
                                            style = QuranTypographyTokens.Caption,
                                            color = colors.primary
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                val isAudioPlaying = audioState.isActive && audioState.isPlaying
                                val playEnabled = audioState.isActive || hasProgress || state.isContinueAudioDownloaded
                                val cd = stringResource(if (isAudioPlaying) R.string.action_pause else R.string.continue_reading)
                                val playFill = if (playEnabled) {
                                    Brush.verticalGradient(
                                        colors = listOf(colors.primary, colors.primaryDark)
                                    )
                                } else {
                                    Brush.verticalGradient(
                                        colors = listOf(colors.chip, colors.chip)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .then(
                                            if (playEnabled && colors.isNeumorphic) {
                                                Modifier.quranOuterShadow(cornerRadius = 24.dp, isDark = false, alpha = 0.12f)
                                            } else {
                                                Modifier
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .combinedClickable(
                                                enabled = playEnabled,
                                                onClick = {
                                                    if (audioState.isActive) {
                                                        container.audioController.togglePlayPause()
                                                    } else {
                                                        viewModel.onContinuePlayOrOpen { sId, pg ->
                                                            onOpenReader(sId, 1, pg)
                                                        }
                                                    }
                                                },
                                                onLongClick = { showOpenTooltip = !showOpenTooltip }
                                            )
                                            .testTag("continue_play_button"),
                                        shape = CircleShape,
                                        color = if (playEnabled) colors.primaryDark else colors.chip,
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = if (playEnabled) colors.primaryDark else colors.divider
                                        ),
                                        shadowElevation = 0.dp,
                                        tonalElevation = 0.dp
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(playFill),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isAudioPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                contentDescription = cd,
                                                tint = if (playEnabled) Color.White else colors.textTertiary,
                                                modifier = Modifier.size(23.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Access
            item(key = "quick_access") {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                            .padding(horizontal = horizontalPad)
                            .padding(top = 18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.quick_access),
                                style = QuranTypographyTokens.SectionTitle,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onOpenMore)
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("quick_access_see_all"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.see_all),
                                    style = QuranTypographyTokens.Label,
                                    color = colors.primary
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickAccessTile(
                                tileIndex = 0,
                                kind = FormationIconKind.READ_QURAN,
                                simpleIcon = Icons.Outlined.AutoStories,
                                useSimpleIcons = state.settings.useSimpleQuickIcons,
                                label = stringResource(R.string.tile_read_quran),
                                onClick = onOpenQuranTab,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tile_read_quran")
                            )
                            QuickAccessTile(
                                tileIndex = 1,
                                kind = FormationIconKind.LISTEN,
                                simpleIcon = Icons.Outlined.Headphones,
                                useSimpleIcons = state.settings.useSimpleQuickIcons,
                                label = stringResource(R.string.tile_listen),
                                onClick = onOpenAudio,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tile_listen")
                            )
                            QuickAccessTile(
                                tileIndex = 2,
                                kind = FormationIconKind.BOOKMARKS,
                                simpleIcon = Icons.Outlined.BookmarkBorder,
                                useSimpleIcons = state.settings.useSimpleQuickIcons,
                                label = stringResource(R.string.tile_bookmarks),
                                onClick = onOpenBookmarks,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tile_bookmarks")
                            )
                            QuickAccessTile(
                                tileIndex = 3,
                                kind = FormationIconKind.DOWNLOADS,
                                simpleIcon = Icons.Outlined.CloudDownload,
                                useSimpleIcons = state.settings.useSimpleQuickIcons,
                                label = stringResource(R.string.tile_downloads),
                                onClick = onOpenDownloads,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tile_downloads")
                            )
                        }
                    }
                }
            }

            // Prayer Times Card (placed above Hadith of the Day)
            item(key = "prayer_times") {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    PrayerTimesCard(
                        today = today,
                        prayerTimes = prayerTimes,
                        nextPrayer = nextPrayer,
                        cityName = state.settings.selectedCityName,
                        use24Hour = use24Hour,
                        isArabic = isArabic,
                        onOpenCityPicker = { showCityPicker = true },
                        onOpenDetails = { showDetailedPrayerTimes = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                            .padding(horizontal = horizontalPad)
                            .padding(top = 18.dp)
                    )
                }
            }

            // 12-Hour Auto-Rotating Hadith Reflection
            if (reflectionHadith != null) {
                item(key = "daily_reflections") {
                    val activeScript = LocalArabicScript.current
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = horizontalPad)
                                .padding(top = 18.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.reflection_hadith_title),
                                    style = QuranTypographyTokens.SectionTitle,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = colors.primarySoft,
                                    border = BorderStroke(0.75.dp, colors.primary.copy(alpha = 0.25f))
                                ) {
                                    Text(
                                        text = stringResource(R.string.reflection_12h_badge),
                                        style = QuranTypographyTokens.Caption.copy(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = colors.primary,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            val rHadith = reflectionHadith
                            val rBook = reflectionHadithBook
                            if (rHadith != null) {
                                ReflectionHadithCard(
                                    hadith = rHadith,
                                    book = rBook,
                                    script = activeScript,
                                    onClick = { onOpenHadith(rHadith.bookId, rHadith.hadithNumber) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            // Surah List inside a bounded scrollable container
            item(key = "surah_list_container") {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                            .padding(
                                start = (horizontalPad - 4.dp).coerceAtLeast(6.dp),
                                end = horizontalPad + 24.dp
                            )
                            .padding(top = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.surah_list),
                                style = QuranTypographyTokens.SectionTitle,
                                color = colors.textPrimary
                            )
                            Surface(
                                onClick = {
                                    if (showSurahSearch) {
                                        surahSearchQuery = ""
                                    }
                                    showSurahSearch = !showSurahSearch
                                },
                                shape = RoundedCornerShape(50),
                                color = if (showSurahSearch) colors.primary else colors.primarySoft,
                                border = BorderStroke(0.9.dp, colors.primary.copy(alpha = if (showSurahSearch) 0.9f else 0.30f)),
                                modifier = Modifier.testTag("home_surah_search_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (showSurahSearch) Icons.Outlined.Close else Icons.Outlined.Search,
                                        contentDescription = if (showSurahSearch) "Close Surah search" else "Search Surahs",
                                        tint = if (showSurahSearch) Color.White else colors.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (showSurahSearch) "Close" else "Search",
                                        style = QuranTypographyTokens.Caption.copy(
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = if (showSurahSearch) Color.White else colors.primary
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = showSurahSearch) {
                            OutlinedTextField(
                                value = surahSearchQuery,
                                onValueChange = { surahSearchQuery = it },
                                placeholder = {
                                    Text(
                                        text = "Search by name or number (e.g. Yaseen, 36)...",
                                        style = QuranTypographyTokens.Caption,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                singleLine = true,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                trailingIcon = {
                                    if (surahSearchQuery.isNotEmpty()) {
                                        IconButton(onClick = { surahSearchQuery = "" }) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "Clear search",
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colors.primary,
                                    unfocusedBorderColor = colors.divider,
                                    focusedContainerColor = colors.surface,
                                    unfocusedContainerColor = colors.surface,
                                    focusedTextColor = colors.textPrimary,
                                    unfocusedTextColor = colors.textPrimary,
                                    cursorColor = colors.primary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                                    .testTag("home_surah_search_input")
                            )
                        }

                        QuranCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(360.dp)
                                .testTag("home_surah_container"),
                            shape = RoundedCornerShape(24.dp),
                            shadowElevation = 4.dp
                        ) {
                            if (filteredSurahs.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No surah matches \"$surahSearchQuery\"",
                                        style = QuranTypographyTokens.Body,
                                        color = colors.textSecondary,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(20.dp)
                                    )
                                }
                            } else {
                                LazyColumn(
                                    state = surahListState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .nestedScroll(surahNestedScrollConnection)
                                        .testTag("home_surah_inner_list"),
                                    contentPadding = PaddingValues(vertical = 6.dp)
                                ) {
                                    if (columnCount > 1) {
                                        val rows = filteredSurahs.chunked(columnCount)
                                        itemsIndexed(rows, key = { idx, _ -> "grid_row_$idx" }) { rIdx, rowItems ->
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    rowItems.forEach { surah ->
                                                        Box(modifier = Modifier.weight(1f)) {
                                                            SurahRow(
                                                                surah = surah,
                                                                isArabicUi = isArabic,
                                                                onClick = { onOpenReader(surah.id, 1, surah.startPage) },
                                                                startPadding = 10.dp,
                                                                endPadding = 14.dp,
                                                                modifier = Modifier.testTag("surah_row_${surah.id}")
                                                            )
                                                        }
                                                    }
                                                    repeat(columnCount - rowItems.size) {
                                                        Spacer(modifier = Modifier.weight(1f))
                                                    }
                                                }
                                                if (rIdx < rows.lastIndex) {
                                                    HorizontalDivider(
                                                        modifier = Modifier.padding(horizontal = 16.dp),
                                                        color = colors.divider
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        itemsIndexed(filteredSurahs, key = { _, item -> item.id }) { idx, surah ->
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                SurahRow(
                                                    surah = surah,
                                                    isArabicUi = isArabic,
                                                    onClick = { onOpenReader(surah.id, 1, surah.startPage) },
                                                    startPadding = 10.dp,
                                                    endPadding = 14.dp,
                                                    modifier = Modifier.testTag("surah_row_${surah.id}")
                                                )
                                                if (idx < filteredSurahs.lastIndex) {
                                                    HorizontalDivider(
                                                        modifier = Modifier.padding(start = 62.dp, end = 14.dp),
                                                        color = colors.divider
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCityPicker) {
        CityPickerDialog(
            quranRepository = container.quranRepository,
            onUseDeviceLocation = {
                showCityPicker = false
                runCatching {
                    homeLocationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                }
            },
            onSelectCity = { city ->
                scope.launch {
                    container.preferences.setCity(
                        cityId = city.id,
                        cityName = city.name,
                        lat = city.latitude,
                        lon = city.longitude,
                        timezone = city.timezone,
                        usingDeviceLocation = false
                    )
                }
                showCityPicker = false
            },
            onDismiss = { showCityPicker = false }
        )
    }

    if (showDetailedPrayerTimes) {
        DetailedSalahTimesSheet(
            today = today,
            prayerTimes = prayerTimes,
            nextPrayer = nextPrayer,
            nowTime = nowTime,
            cityName = state.settings.selectedCityName,
            calculationMethodId = state.settings.calculationMethod,
            asrMethodId = state.settings.asrMethod,
            use24Hour = use24Hour,
            isArabic = isArabic,
            onOpenCityPicker = {
                showDetailedPrayerTimes = false
                showCityPicker = true
            },
            onDismiss = { showDetailedPrayerTimes = false }
        )
    }
}

@Composable
private fun QuickAccessTile(
    tileIndex: Int,
    kind: FormationIconKind,
    simpleIcon: androidx.compose.ui.graphics.vector.ImageVector,
    useSimpleIcons: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalQuranColors.current
    val isNeu = colors.isNeumorphic
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
        label = "quick_tile_scale"
    )

    val cycleT = rememberFormationCycleProgress(
        phaseOffsetMs = tileIndex * 340,
        sessionKey = "home_tile_${kind.name}"
    )
    val frameLift = if (useSimpleIcons) 0f else FormationMotionMath.frameEntranceAmount(cycleT)

    val tileBorder = when {
        colors.isRainGlass -> BorderStroke(0.95.dp, Color(0x528BB8F0))
        colors.isDayNight -> BorderStroke(0.95.dp, colors.divider)
        isNeu -> neumorphicBevelBorder(isDark = colors.isDark, width = 1.dp)
        else -> BorderStroke(0.9.dp, colors.divider)
    }
    BoxWithConstraints(
        modifier = modifier
            .heightIn(min = 64.dp)
            .graphicsLayer {
                val breathScale = if (useSimpleIcons) pressScale else (0.985f + 0.015f * frameLift) * pressScale
                scaleX = breathScale
                scaleY = breathScale
                translationY = -frameLift * with(density) { 1.2.dp.toPx() }
            }
            .then(
                if (isNeu) {
                    Modifier.neumorphicExtruded(
                        cornerRadius = 16.dp,
                        isDark = colors.isDark,
                        offset = 3.dp,
                        blurRadius = 6.dp,
                        strength = if (pressed) 0f else 1f
                    )
                } else {
                    Modifier
                }
            )
    ) {
        val isCompactTile = maxWidth < 80.dp
        val iconFrameSize = if (isCompactTile) 32.dp else 36.dp
        val labelFontSize = if (isCompactTile) 10.sp else 10.5.sp

        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp),
            shape = RoundedCornerShape(16.dp),
            color = colors.surface,
            contentColor = colors.textPrimary,
            border = tileBorder,
            shadowElevation = if (colors.isClassic && !colors.isPureWhite) 1.dp else 0.dp,
            tonalElevation = 0.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        when {
                            isNeu && pressed -> Modifier.background(neumorphicRecessedColor(colors))
                            isNeu -> Modifier.background(neumorphicFaceBrush(colors))
                            !colors.isAtmospheric -> Modifier.background(colors.surface)
                            else -> Modifier
                        }
                    )
                    .then(
                        if (pressed && isNeu) {
                            Modifier.neumorphicInset(
                                cornerRadius = 16.dp,
                                isDark = colors.isDark,
                                offset = 2.5.dp,
                                blurRadius = 5.dp
                            )
                        } else {
                            Modifier
                        }
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (isCompactTile) 2.dp else 4.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (useSimpleIcons) {
                        Box(
                            modifier = Modifier
                                .size(iconFrameSize)
                                .clip(CircleShape)
                                .background(colors.primarySoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = simpleIcon,
                                contentDescription = label,
                                tint = colors.primary,
                                modifier = Modifier.size(if (isCompactTile) 18.dp else 20.dp)
                            )
                        }
                    } else {
                        FormationMotionIcon(
                            kind = kind,
                            inkColor = colors.textPrimary,
                            accentColor = colors.primary,
                            size = iconFrameSize,
                            showBoundaryRing = true,
                            progressOverride = cycleT,
                            modifier = Modifier.semantics {
                                semanticsContentDescription = label
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = label,
                        style = QuranTypographyTokens.Caption.copy(
                            fontSize = labelFontSize,
                            letterSpacing = (-0.2).sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun ReflectionHadithCard(
    hadith: HadithEntry,
    book: HadithBook?,
    script: com.example.data.prefs.ArabicScript,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalQuranColors.current
    val bookLabel = book?.titleEnglish ?: hadith.bookId
    QuranCard(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("home_reflection_hadith"),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(hadithBookCoverRes(hadith.bookId)),
                        contentDescription = bookLabel,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                    Text(
                        text = stringResource(R.string.reflection_hadith_title),
                        style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primary
                    )
                }
                Text(
                    text = "$bookLabel #${hadith.hadithNumber}",
                    style = QuranTypographyTokens.Caption,
                    color = colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (hadith.arabicText.isNotBlank()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = ArabicDiacriticsHelper.formatForScript(hadith.arabicText, script),
                        style = QuranTypographyTokens.quranText(19, script),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Right,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Text(
                text = hadith.englishText,
                style = QuranTypographyTokens.Caption.copy(fontSize = 13.sp, lineHeight = 19.sp),
                color = colors.textSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            if (hadith.narrator.isNotBlank()) {
                Text(
                    text = "— ${hadith.narrator}",
                    style = QuranTypographyTokens.Caption.copy(fontSize = 11.5.sp),
                    color = colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
