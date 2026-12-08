package com.example.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.AppContainer
import com.example.R
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UiStyle
import com.example.data.prefs.UserSettings
import com.example.data.quran.SurahEntity
import com.example.data.user.ProgressEntity
import com.example.domain.usecase.ArabicDiacriticsHelper
import com.example.ui.components.CircleIconButton
import com.example.ui.components.LocalBottomChromePadding
import com.example.ui.components.QuranCard
import com.example.ui.components.SurahRow
import com.example.ui.components.appBackdropBrush
import com.example.ui.components.neumorphicBevelBorder
import com.example.ui.components.neumorphicExtruded
import com.example.ui.components.neumorphicFaceBrush
import com.example.ui.components.neumorphicInset
import com.example.ui.components.neumorphicRecessedColor
import com.example.ui.components.quranOuterShadow
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import com.example.ui.theme.nextThemeOnSwipeLeft
import com.example.ui.theme.toggleUiStyleOnSwipeRight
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

    fun cycleThemeOnSwipeLeft(isSystemDark: Boolean, onApplied: (ThemeMode) -> Unit) {
        val current = uiState.value.settings.themeMode
        val next = nextThemeOnSwipeLeft(current, isSystemDark)
        viewModelScope.launch {
            container.preferences.setThemeMode(next)
            onApplied(next)
        }
    }

    fun toggleUiStyleOnSwipeRight(onApplied: (UiStyle) -> Unit) {
        val current = uiState.value.settings.uiStyle
        val next = toggleUiStyleOnSwipeRight(current)
        viewModelScope.launch {
            container.preferences.setUiStyle(next)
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
    onOpenQuranTab: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenMore: () -> Unit
) {
    val viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory(container))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalQuranColors.current
    val isArabic = state.settings.language == "ar"
    val systemDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var showOpenTooltip by remember { mutableStateOf(false) }
    var bannerThemeMode by remember { mutableStateOf<ThemeMode?>(null) }
    var bannerUiStyle by remember { mutableStateOf<UiStyle?>(null) }
    var bannerTriggerCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(bannerTriggerCount) {
        if (bannerTriggerCount > 0) {
            delay(1700L)
            bannerThemeMode = null
            bannerUiStyle = null
        }
    }

    val showScrollToTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex >= 4 }
    }
    val swipeThresholdPx = remember(density) { with(density) { 64.dp.toPx() } }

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
                                viewModel.cycleThemeOnSwipeLeft(systemDark) { nextMode ->
                                    bannerUiStyle = null
                                    bannerThemeMode = nextMode
                                    bannerTriggerCount += 1
                                }
                            } else if (cumulativeDragX >= swipeThresholdPx) {
                                triggeredForGesture = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.toggleUiStyleOnSwipeRight { nextStyle ->
                                    bannerThemeMode = null
                                    bannerUiStyle = nextStyle
                                    bannerTriggerCount += 1
                                }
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
                // Header band (dissolved mosque sky on Light/Dark; clean open Rain Glass on RAIN_GLASS)
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (!colors.isRainGlass) {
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
                                val isNeu = !colors.isRainGlass && !colors.isClassic
                                val rimBorder = when {
                                    colors.isRainGlass -> BorderStroke(0.9.dp, Color(0x528BB8F0))
                                    colors.isClassic -> BorderStroke(0.75.dp, colors.divider)
                                    else -> neumorphicBevelBorder(isDark = colors.isDark, width = 1.dp)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(QuranDimens.IconCircleSize)
                                        .then(
                                            if (isNeu) {
                                                Modifier.neumorphicExtruded(
                                                    cornerRadius = 22.dp,
                                                    isDark = colors.isDark,
                                                    offset = 3.dp,
                                                    blurRadius = 5.5.dp
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.surface,
                                        border = rimBorder,
                                        shadowElevation = if (colors.isClassic) 1.dp else 0.dp,
                                        tonalElevation = 0.dp,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Image(
                                            painter = painterResource(R.drawable.img_mosque_emblem),
                                            contentDescription = stringResource(R.string.app_name),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CircleIconButton(
                                        icon = Icons.Outlined.Search,
                                        contentDescription = stringResource(R.string.reader_search),
                                        onClick = onOpenSearch,
                                        modifier = Modifier.testTag("home_search_button")
                                    )
                                    CircleIconButton(
                                        icon = Icons.Outlined.Settings,
                                        contentDescription = stringResource(R.string.settings_title),
                                        onClick = onOpenSettings,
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
                val surahTitle = if (savedSurah != null) {
                    if (isArabic) ArabicDiacriticsHelper.formatSilkDisplay(savedSurah.nameArabic)
                    else "${savedSurah.nameTransliteration}  ${ArabicDiacriticsHelper.formatSilkDisplay(savedSurah.nameArabic)}"
                } else {
                    "Al-Fatiha"
                }

                val isNeu = !colors.isRainGlass && !colors.isClassic
                val cardBorder = when {
                    colors.isRainGlass -> BorderStroke(0.95.dp, Color(0x528BB8F0))
                    colors.isClassic -> BorderStroke(0.95.dp, colors.divider)
                    else -> neumorphicBevelBorder(isDark = colors.isDark, width = 1.dp)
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
                                        cornerRadius = 24.dp,
                                        isDark = colors.isDark,
                                        offset = 5.dp,
                                        blurRadius = 9.dp
                                    )
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 94.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .clickable {
                                    onOpenReader(savedSurah?.id ?: 1, 1, savedPage)
                                }
                                .testTag("continue_reading_card"),
                            shape = RoundedCornerShape(24.dp),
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
                                            !colors.isRainGlass -> Modifier.background(colors.surface)
                                            else -> Modifier
                                        }
                                    )
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.img_quran_book_icon),
                                    contentDescription = surahTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (hasProgress) surahTitle else stringResource(R.string.start_reading),
                                        style = QuranTypographyTokens.SectionTitle,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = if (hasProgress) {
                                            stringResource(R.string.page_of_604, savedPage, state.continueJuz)
                                        } else {
                                            "$surahTitle • ${stringResource(R.string.page_of_604, 1, 1)}"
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
                                val playEnabled = hasProgress || state.isContinueAudioDownloaded
                                val cd = stringResource(R.string.continue_reading)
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
                                        .size(QuranDimens.PlayButtonSize)
                                        .then(
                                            if (playEnabled && !colors.isRainGlass && !colors.isClassic) {
                                                Modifier.quranOuterShadow(cornerRadius = 28.dp, isDark = colors.isDark, alpha = 0.12f)
                                            } else {
                                                Modifier
                                            }
                                        )
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .combinedClickable(
                                                enabled = playEnabled,
                                                onClick = {
                                                    viewModel.onContinuePlayOrOpen { sId, pg ->
                                                        onOpenReader(sId, 1, pg)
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
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = cd,
                                                tint = if (playEnabled) Color.White else colors.textTertiary,
                                                modifier = Modifier.size(28.dp)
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
                                icon = Icons.AutoMirrored.Outlined.MenuBook,
                                label = stringResource(R.string.tile_read_quran),
                                onClick = onOpenQuranTab,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tile_read_quran")
                            )
                            QuickAccessTile(
                                icon = Icons.Outlined.Headphones,
                                label = stringResource(R.string.tile_listen),
                                onClick = onOpenAudio,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tile_listen")
                            )
                            QuickAccessTile(
                                icon = Icons.Outlined.BookmarkBorder,
                                label = stringResource(R.string.tile_bookmarks),
                                onClick = onOpenBookmarks,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tile_bookmarks")
                            )
                            QuickAccessTile(
                                icon = Icons.Outlined.EditNote,
                                label = stringResource(R.string.tile_notes),
                                onClick = onOpenNotes,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tile_notes")
                            )
                        }
                    }
                }
            }

            // Surah List header
            item(key = "surah_list_header") {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                            .align(Alignment.Center)
                            .padding(horizontal = horizontalPad)
                            .padding(top = 20.dp, bottom = 10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.surah_list),
                            style = QuranTypographyTokens.SectionTitle,
                            color = colors.textPrimary
                        )
                    }
                }
            }

            if (columnCount > 1) {
                val rows = state.surahs.chunked(columnCount)
                itemsIndexed(rows, key = { idx, _ -> "grid_row_$idx" }) { _, rowItems ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = horizontalPad, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { surah ->
                                QuranCard(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(20.dp),
                                    shadowElevation = 4.dp
                                ) {
                                    SurahRow(
                                        surah = surah,
                                        isArabicUi = isArabic,
                                        onClick = { onOpenReader(surah.id, 1, surah.startPage) },
                                        modifier = Modifier.testTag("surah_row_${surah.id}")
                                    )
                                }
                            }
                            repeat(columnCount - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(state.surahs, key = { _, item -> item.id }) { _, surah ->
                    QuranCard(
                        modifier = Modifier
                            .padding(horizontal = horizontalPad, vertical = 4.5.dp),
                        shape = RoundedCornerShape(20.dp),
                        shadowElevation = 4.dp
                    ) {
                        SurahRow(
                            surah = surah,
                            isArabicUi = isArabic,
                            onClick = { onOpenReader(surah.id, 1, surah.startPage) },
                            modifier = Modifier.testTag("surah_row_${surah.id}")
                        )
                    }
                }
            }
        }

        // Non-overlapping auto-dismissing theme/style toast indicator near top below app bar
        AnimatedVisibility(
            visible = bannerThemeMode != null || bannerUiStyle != null,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = QuranDimens.TopBarHeight + 8.dp, start = 20.dp, end = 20.dp)
        ) {
            val bannerText = when {
                bannerUiStyle != null -> {
                    val styleLabel = when (bannerUiStyle) {
                        UiStyle.CLASSIC -> stringResource(R.string.ui_style_classic)
                        UiStyle.SOFT_NEUMORPHIC, null -> stringResource(R.string.ui_style_soft_neumorphic)
                    }
                    stringResource(R.string.ui_style_switched_format, styleLabel)
                }
                else -> {
                    val themeLabel = when (bannerThemeMode) {
                        ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                        ThemeMode.DARK -> stringResource(R.string.theme_dark)
                        ThemeMode.RAIN_GLASS -> stringResource(R.string.theme_rain_glass)
                        ThemeMode.SYSTEM, null -> stringResource(R.string.theme_system)
                    }
                    stringResource(R.string.theme_switched_format, themeLabel)
                }
            }
            val bannerBg = if (colors.isRainGlass) colors.sheetSurface else colors.surface
            val bannerBorder = if (colors.isRainGlass) colors.primary.copy(alpha = 0.72f) else colors.primary.copy(alpha = 0.45f)
            Surface(
                shape = RoundedCornerShape(50),
                color = bannerBg.copy(alpha = 1f),
                border = BorderStroke(1.dp, bannerBorder),
                shadowElevation = 8.dp,
                tonalElevation = 0.dp,
                modifier = Modifier.testTag("home_theme_swipe_banner")
            ) {
                Row(
                    modifier = Modifier
                        .background(bannerBg.copy(alpha = 1f))
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Palette,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = bannerText,
                        style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Bottom floating Scroll-to-Top button when scrolled a handful of items down on Home
        AnimatedVisibility(
            visible = showScrollToTop,
            enter = fadeIn() + scaleIn(initialScale = 0.8f),
            exit = fadeOut() + scaleOut(targetScale = 0.8f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = horizontalPad, bottom = bottomChromePad + 14.dp)
        ) {
            val isNeu = !colors.isRainGlass && !colors.isClassic
            val fabBg = if (colors.isRainGlass) colors.sheetSurface.copy(alpha = 1f) else colors.surface
            val fabBorder = when {
                colors.isRainGlass -> BorderStroke(1.dp, colors.primary.copy(alpha = 0.65f))
                colors.isClassic -> BorderStroke(1.dp, colors.divider)
                else -> neumorphicBevelBorder(isDark = colors.isDark, width = 1.dp)
            }
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .then(
                        if (isNeu) {
                            Modifier.neumorphicExtruded(
                                cornerRadius = 25.dp,
                                isDark = colors.isDark,
                                offset = 3.5.dp,
                                blurRadius = 6.5.dp
                            )
                        } else {
                            Modifier
                        }
                    )
            ) {
                Surface(
                    onClick = { scope.launch { listState.animateScrollToItem(0) } },
                    shape = CircleShape,
                    color = fabBg,
                    contentColor = colors.primary,
                    border = fabBorder,
                    shadowElevation = if (colors.isRainGlass || colors.isClassic) 6.dp else 0.dp,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("home_scroll_to_top")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                when {
                                    isNeu -> Modifier.background(neumorphicFaceBrush(colors, fabBg))
                                    !colors.isRainGlass -> Modifier.background(fabBg)
                                    else -> Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowUp,
                            contentDescription = stringResource(R.string.scroll_to_top),
                            tint = colors.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAccessTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalQuranColors.current
    val isNeu = !colors.isRainGlass && !colors.isClassic
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "quick_tile_scale"
    )
    val tileBorder = when {
        colors.isRainGlass -> BorderStroke(0.95.dp, Color(0x528BB8F0))
        colors.isClassic -> BorderStroke(0.95.dp, colors.divider)
        else -> neumorphicBevelBorder(isDark = colors.isDark, width = 1.dp)
    }
    BoxWithConstraints(
        modifier = modifier
            .heightIn(min = 88.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (isNeu) {
                    Modifier.neumorphicExtruded(
                        cornerRadius = 22.dp,
                        isDark = colors.isDark,
                        offset = 4.dp,
                        blurRadius = 7.dp,
                        strength = if (pressed) 0f else 1f
                    )
                } else {
                    Modifier
                }
            )
    ) {
        val isCompactTile = maxWidth < 80.dp
        val circleSize = if (isCompactTile) 34.dp else 40.dp
        val iconSize = if (isCompactTile) 17.dp else 20.dp
        val labelFontSize = if (isCompactTile) 10.5.sp else 11.5.sp

        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 88.dp),
            shape = RoundedCornerShape(22.dp),
            color = colors.surface,
            contentColor = colors.textPrimary,
            border = tileBorder,
            shadowElevation = if (colors.isClassic) 1.dp else 0.dp,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        when {
                            isNeu && pressed -> Modifier.background(neumorphicRecessedColor(colors))
                            isNeu -> Modifier.background(neumorphicFaceBrush(colors))
                            !colors.isRainGlass -> Modifier.background(colors.surface)
                            else -> Modifier
                        }
                    )
                    .then(
                        if (pressed && isNeu) {
                            Modifier.neumorphicInset(
                                cornerRadius = 22.dp,
                                isDark = colors.isDark,
                                offset = 3.dp,
                                blurRadius = 5.5.dp
                            )
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = if (isCompactTile) 2.dp else 4.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(circleSize)
                        .clip(CircleShape)
                        .background(
                            when {
                                colors.isRainGlass || colors.isClassic -> colors.primarySoft
                                else -> neumorphicRecessedColor(colors)
                            }
                        )
                        .then(
                            if (isNeu) {
                                Modifier.neumorphicInset(
                                    cornerRadius = circleSize / 2,
                                    isDark = colors.isDark,
                                    offset = 3.dp,
                                    blurRadius = 5.dp
                                )
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = colors.primary,
                        modifier = Modifier.size(iconSize)
                    )
                }
                Spacer(modifier = Modifier.height(7.dp))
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
