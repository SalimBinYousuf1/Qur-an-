package com.example.feature.home

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.layout.ContentScale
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
import com.example.data.prefs.UserSettings
import com.example.data.quran.SurahEntity
import com.example.data.user.ProgressEntity
import com.example.domain.usecase.ArabicDiacriticsHelper
import com.example.ui.components.CircleIconButton
import com.example.ui.components.LocalBottomChromePadding
import com.example.ui.components.QuranGlassCard
import com.example.ui.components.SurahRow
import com.example.ui.components.appleBackdropBrush
import com.example.ui.components.appleGlassBorderBrush
import com.example.ui.components.appleGlassFillBrush
import com.example.ui.components.appleOuterShadow
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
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
    var showOpenTooltip by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(appleBackdropBrush())
            .testTag("home_screen")
    ) {
        val isWide = maxWidth >= 600.dp
        val bottomChromePad = LocalBottomChromePadding.current

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 24.dp + bottomChromePad)
        ) {
            item {
                // Header band with sunlit mosque sky image dissolving cleanly into backdrop
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(R.drawable.img_mosque_sky_header),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = if (colors.isDark) 0.24f else 0.56f,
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

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = QuranDimens.ScreenHorizontalPadding)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(QuranDimens.TopBarHeight),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.divider),
                                modifier = Modifier.size(QuranDimens.IconCircleSize)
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

            // Continue reading Apple Liquid Glass card
            item {
                val hasProgress = state.progress != null
                val savedPage = state.progress?.lastPage ?: 1
                val savedSurah = state.continueSurah
                val surahTitle = if (savedSurah != null) {
                    if (isArabic) ArabicDiacriticsHelper.formatSilkDisplay(savedSurah.nameArabic)
                    else "${savedSurah.nameTransliteration}  ${ArabicDiacriticsHelper.formatSilkDisplay(savedSurah.nameArabic)}"
                } else {
                    "Al-Fatiha"
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = QuranDimens.ScreenHorizontalPadding)
                        .padding(top = 12.dp)
                        .appleOuterShadow(cornerRadius = 22.dp, isDark = colors.isDark)
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable {
                                onOpenReader(savedSurah?.id ?: 1, 1, savedPage)
                            }
                            .testTag("continue_reading_card"),
                        shape = RoundedCornerShape(22.dp),
                        color = Color.Transparent,
                        border = BorderStroke(0.9.dp, appleGlassBorderBrush()),
                        shadowElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    appleGlassFillBrush(
                                        topAlphaLight = 0.80f,
                                        bottomAlphaLight = 0.64f,
                                        topAlphaDark = 0.74f,
                                        bottomAlphaDark = 0.58f
                                    )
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
                                    colors = listOf(colors.primary.copy(alpha = 0.94f), colors.primaryDark.copy(alpha = 0.98f))
                                )
                            } else {
                                Brush.verticalGradient(
                                    colors = listOf(colors.chip.copy(alpha = 0.8f), colors.chip.copy(alpha = 0.65f))
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(QuranDimens.PlayButtonSize)
                                    .then(
                                        if (playEnabled) {
                                            Modifier.appleOuterShadow(cornerRadius = 28.dp, isDark = colors.isDark, alpha = 0.16f)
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
                                    color = Color.Transparent,
                                    border = BorderStroke(
                                        width = 0.9.dp,
                                        color = if (playEnabled) Color.White.copy(alpha = 0.35f) else colors.divider
                                    ),
                                    shadowElevation = 0.dp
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

            // Quick Access
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = QuranDimens.ScreenHorizontalPadding)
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
                            color = colors.textPrimary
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

            // Surah List header
            item {
                Text(
                    text = stringResource(R.string.surah_list),
                    style = QuranTypographyTokens.SectionTitle,
                    color = colors.textPrimary,
                    modifier = Modifier
                        .padding(horizontal = QuranDimens.ScreenHorizontalPadding)
                        .padding(top = 20.dp, bottom = 10.dp)
                )
            }

            if (isWide) {
                val pairs = state.surahs.chunked(2)
                itemsIndexed(pairs, key = { idx, _ -> "pair_$idx" }) { _, pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { surah ->
                            QuranGlassCard(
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
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                itemsIndexed(state.surahs, key = { _, item -> item.id }) { _, surah ->
                    QuranGlassCard(
                        modifier = Modifier
                            .padding(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 4.5.dp),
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
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "quick_tile_scale"
    )
    Box(
        modifier = modifier
            .height(92.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .appleOuterShadow(cornerRadius = 20.dp, isDark = colors.isDark)
    ) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(20.dp),
            color = Color.Transparent,
            border = BorderStroke(0.85.dp, appleGlassBorderBrush()),
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(appleGlassFillBrush())
                    .padding(horizontal = 4.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.primarySoft.copy(alpha = 0.80f),
                    border = BorderStroke(0.75.dp, colors.primary.copy(alpha = 0.22f)),
                    shadowElevation = 0.dp,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(7.dp))
                Text(
                    text = label,
                    style = QuranTypographyTokens.Caption.copy(
                        fontSize = 11.5.sp,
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
