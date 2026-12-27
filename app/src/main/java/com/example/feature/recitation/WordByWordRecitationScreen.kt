package com.example.feature.recitation

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.FastRewind
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.RepeatOne
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.AppContainer
import com.example.data.prefs.UserSettings
import com.example.data.quran.SurahEntity
import com.example.ui.components.CardSection
import com.example.ui.components.QuranOpaqueDialog
import com.example.ui.components.QuranSnackbarHost
import com.example.ui.components.StandardTopBar
import com.example.ui.components.appBackdropBrush
import com.example.ui.theme.AmiriFamily
import com.example.ui.theme.AmiriQuranFamily
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class WbwRepeatMode(val label: String) {
    OFF("Off"),
    AYAH("Ayah"),
    SURAH("Surah")
}

private enum class WbwSleepOption(val label: String, val minutes: Int?) {
    OFF("Off", null),
    M15("15m", 15),
    M30("30m", 30),
    M45("45m", 45),
    END_OF_SURAH("End of Surah", null)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordByWordRecitationScreen(
    container: AppContainer,
    initialSurahId: Int = 1,
    onBack: () -> Unit
) {
    val colors = LocalQuranColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    val settings by container.preferences.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
    val surahs by container.quranRepository.observeAllSurahs().collectAsStateWithLifecycle(initialValue = emptyList())

    val repository = remember(context) { WordByWordRepository(context) }

    var selectedSurahId by remember { mutableIntStateOf(initialSurahId.coerceIn(1, 114)) }
    var selectedReciter by remember {
        mutableStateOf(WordByWordCatalog.reciterForAppId(settings.selectedReciterId))
    }

    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var surahData by remember { mutableStateOf<RecitationSurahData?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }

    // Playback state
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var userDraggingSlider by remember { mutableStateOf(false) }
    var sliderDragFraction by remember { mutableFloatStateOf(0f) }

    // Controls
    var speed by remember { mutableFloatStateOf(1.0f) }
    var repeatMode by remember { mutableStateOf(WbwRepeatMode.OFF) }
    var ayahRepeatTarget by remember { mutableIntStateOf(1) }
    var currentAyahLoopCount by remember { mutableIntStateOf(0) }
    var lastLoopAyahIdx by remember { mutableIntStateOf(-1) }
    var sleepOption by remember { mutableStateOf(WbwSleepOption.OFF) }
    var sleepRemainingSec by remember { mutableIntStateOf(0) }

    // Display options
    var showSpotlight by remember { mutableStateOf(true) }
    var showWordTranslation by remember { mutableStateOf(true) }
    var showWordTranslit by remember { mutableStateOf(true) }
    var showAyahGloss by remember { mutableStateOf(true) }
    var autoScroll by remember { mutableStateOf(true) }

    // Dialogs
    var showSurahPicker by remember { mutableStateOf(false) }
    var showReciterPicker by remember { mutableStateOf(false) }
    var showOptionsDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .build()
    }

    // Release player cleanly & restore screen wake flag
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                isPlaying = false
                scope.launch {
                    snackbarHostState.showSnackbar("Audio stream unavailable. Check internet and retry.")
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY && exoPlayer.duration > 0L) {
                    durationMs = exoPlayer.duration
                }
                if (playbackState == Player.STATE_ENDED) {
                    when {
                        sleepOption == WbwSleepOption.END_OF_SURAH -> {
                            isPlaying = false
                            sleepOption = WbwSleepOption.OFF
                            sleepRemainingSec = 0
                        }
                        repeatMode == WbwRepeatMode.SURAH -> {
                            exoPlayer.seekTo(0L)
                            exoPlayer.play()
                        }
                        else -> {
                            isPlaying = false
                        }
                    }
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Keep screen on while actively playing
    DisposableEffect(isPlaying) {
        val window = (context as? Activity)?.window
        if (isPlaying) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Load real word-by-word data + chapter MP3
    LaunchedEffect(selectedSurahId, selectedReciter.quranComId, reloadKey) {
        isLoading = true
        errorMessage = null
        positionMs = 0L
        durationMs = 0L
        currentAyahLoopCount = 0
        lastLoopAyahIdx = -1
        exoPlayer.stop()

        val result = repository.loadSurah(selectedSurahId, selectedReciter)
        result.onSuccess { data ->
            surahData = data
            durationMs = data.totalDurationMs
            exoPlayer.setMediaItem(MediaItem.fromUri(data.audioUrl))
            exoPlayer.setPlaybackSpeed(speed)
            exoPlayer.prepare()
            isLoading = false
        }.onFailure { err ->
            surahData = null
            isLoading = false
            errorMessage = err.message ?: "Unable to load live word timings. Check your internet connection."
        }
    }

    // Apply playback speed dynamically
    LaunchedEffect(speed) {
        exoPlayer.setPlaybackSpeed(speed)
    }

    // Sleep timer countdown
    LaunchedEffect(sleepOption, isPlaying) {
        val mins = sleepOption.minutes
        if (mins == null || !isPlaying) {
            if (sleepOption == WbwSleepOption.OFF) sleepRemainingSec = 0
            return@LaunchedEffect
        }
        if (sleepRemainingSec <= 0) sleepRemainingSec = mins * 60
        while (sleepRemainingSec > 0 && isPlaying) {
            delay(1000L)
            sleepRemainingSec -= 1
        }
        if (sleepRemainingSec <= 0 && sleepOption.minutes != null) {
            exoPlayer.pause()
            sleepOption = WbwSleepOption.OFF
            snackbarHostState.showSnackbar("Sleep timer finished — recitation paused.")
        }
    }

    // High-frequency 40ms polling for razor-sharp word highlighting & ayah repeat loop
    LaunchedEffect(isPlaying, surahData, repeatMode, ayahRepeatTarget) {
        while (isPlaying) {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            positionMs = pos
            val dur = exoPlayer.duration
            if (dur > 0L) durationMs = dur

            val data = surahData
            if (data != null && data.ayahs.isNotEmpty() && repeatMode == WbwRepeatMode.AYAH) {
                val ptr = WordByWordCatalog.findActiveWord(data, pos)
                val targetIdx = if (lastLoopAyahIdx in data.ayahs.indices) lastLoopAyahIdx else ptr.ayahIndex
                val ayah = data.ayahs[targetIdx]
                if (pos >= ayah.endMs - 80L) {
                    if (ayahRepeatTarget == 0 || currentAyahLoopCount + 1 < ayahRepeatTarget) {
                        currentAyahLoopCount++
                        lastLoopAyahIdx = targetIdx
                        exoPlayer.seekTo(ayah.startMs)
                    } else {
                        currentAyahLoopCount = 0
                        lastLoopAyahIdx = (targetIdx + 1).coerceAtMost(data.ayahs.lastIndex)
                    }
                } else if (lastLoopAyahIdx == -1) {
                    lastLoopAyahIdx = targetIdx
                }
            }
            delay(40L)
        }
    }

    val activePointer = remember(surahData, positionMs) {
        val data = surahData
        if (data != null) WordByWordCatalog.findActiveWord(data, positionMs)
        else ActiveWordPointer(0, 0)
    }

    val currentAyah = surahData?.ayahs?.getOrNull(activePointer.ayahIndex)
    val currentWord = currentAyah?.words?.getOrNull(activePointer.wordIndex)
    val currentSurah = remember(surahs, selectedSurahId) {
        surahs.firstOrNull { it.id == selectedSurahId }
    }

    // Smooth auto-scroll to active ayah
    LaunchedEffect(activePointer.ayahIndex, autoScroll, surahData) {
        if (autoScroll && surahData != null && activePointer.ayahIndex >= 0) {
            // Item 0 is optional spotlight card; offset accordingly
            val targetItem = if (showSpotlight) activePointer.ayahIndex + 1 else activePointer.ayahIndex
            runCatching { listState.animateScrollToItem(targetItem) }
        }
    }

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            // Pause background AudioController so two reciters never overlap
            runCatching { container.audioController.pause() }
            if (exoPlayer.playbackState == Player.STATE_ENDED) {
                exoPlayer.seekTo(0L)
            }
            exoPlayer.play()
        }
    }

    fun seekToMs(ms: Long) {
        val safe = ms.coerceIn(0L, durationMs.coerceAtLeast(1L))
        positionMs = safe
        exoPlayer.seekTo(safe)
        surahData?.let { data ->
            lastLoopAyahIdx = WordByWordCatalog.findActiveWord(data, safe).ayahIndex
            currentAyahLoopCount = 0
        }
    }

    fun jumpToAyah(offset: Int) {
        val data = surahData ?: return
        if (data.ayahs.isEmpty()) return
        val nextIdx = (activePointer.ayahIndex + offset).coerceIn(0, data.ayahs.lastIndex)
        seekToMs(data.ayahs[nextIdx].startMs)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackdropBrush())
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { QuranSnackbarHost(snackbarHostState) },
            topBar = {
                StandardTopBar(
                    title = currentSurah?.nameTransliteration ?: "Surah $selectedSurahId",
                    onBack = onBack,
                    trailing = {
                        IconButton(
                            onClick = { showOptionsDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("wbw_options_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Display options",
                                tint = colors.textPrimary
                            )
                        }
                    }
                )
            },
            bottomBar = {
                WordByWordControlDeck(
                    isPlaying = isPlaying,
                    enabled = surahData != null && !isLoading,
                    positionMs = if (userDraggingSlider) (sliderDragFraction * durationMs).toLong() else positionMs,
                    durationMs = durationMs,
                    speed = speed,
                    repeatMode = repeatMode,
                    ayahRepeatTarget = ayahRepeatTarget,
                    sleepOption = sleepOption,
                    sleepRemainingSec = sleepRemainingSec,
                    onScrubStart = { frac ->
                        userDraggingSlider = true
                        sliderDragFraction = frac
                    },
                    onScrubFinish = {
                        val target = (sliderDragFraction * durationMs).toLong()
                        userDraggingSlider = false
                        seekToMs(target)
                    },
                    onPlayPause = { togglePlayPause() },
                    onPrevAyah = { jumpToAyah(-1) },
                    onNextAyah = { jumpToAyah(+1) },
                    onRewind5s = { seekToMs(positionMs - 5000L) },
                    onForward5s = { seekToMs(positionMs + 5000L) },
                    onCycleRepeat = {
                        repeatMode = when (repeatMode) {
                            WbwRepeatMode.OFF -> WbwRepeatMode.AYAH
                            WbwRepeatMode.AYAH -> WbwRepeatMode.SURAH
                            WbwRepeatMode.SURAH -> WbwRepeatMode.OFF
                        }
                        if (repeatMode == WbwRepeatMode.AYAH) {
                            lastLoopAyahIdx = activePointer.ayahIndex
                            currentAyahLoopCount = 0
                        }
                    },
                    onCycleAyahLoopCount = {
                        ayahRepeatTarget = when (ayahRepeatTarget) {
                            1 -> 2
                            2 -> 3
                            3 -> 5
                            5 -> 0 // infinite
                            else -> 1
                        }
                        if (repeatMode != WbwRepeatMode.AYAH && ayahRepeatTarget != 1) {
                            repeatMode = WbwRepeatMode.AYAH
                            lastLoopAyahIdx = activePointer.ayahIndex
                            currentAyahLoopCount = 0
                        }
                    },
                    onOpenSpeed = { showSpeedDialog = true },
                    onOpenSleep = { showSleepDialog = true }
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("word_by_word_screen")
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 800.dp)
                    .padding(padding)
            ) {
                // Quick selector pills: Surah + Reciter
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { showSurahPicker = true },
                        shape = RoundedCornerShape(50),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.divider),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("wbw_surah_picker_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = currentSurah?.let { "${it.id}. ${it.nameTransliteration}" }
                                    ?: "Surah $selectedSurahId",
                                style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        onClick = { showReciterPicker = true },
                        shape = RoundedCornerShape(50),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.divider),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .weight(1.1f)
                            .height(48.dp)
                            .testTag("wbw_reciter_picker_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = selectedReciter.name.substringAfterLast(" "),
                                style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = colors.primary)
                                Text(
                                    text = "Syncing real word-by-word timestamps…",
                                    style = QuranTypographyTokens.Body,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }

                    errorMessage != null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CardSection {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Could not load recitation",
                                        style = QuranTypographyTokens.SectionTitle,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = errorMessage.orEmpty(),
                                        style = QuranTypographyTokens.Caption,
                                        color = colors.textSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                    Button(
                                        onClick = { reloadKey++ },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.primary,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Retry")
                                    }
                                }
                            }
                        }
                    }

                    surahData != null -> {
                        val data = surahData!!
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(
                                horizontal = QuranDimens.ScreenHorizontalPadding,
                                vertical = 8.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (showSpotlight) {
                                item(key = "spotlight_stage") {
                                    SpotlightWordStageCard(
                                        ayah = currentAyah,
                                        word = currentWord,
                                        wordIndex = activePointer.wordIndex,
                                        isPlaying = isPlaying,
                                        showTranslation = showWordTranslation,
                                        showTransliteration = showWordTranslit,
                                        reciterStyle = selectedReciter.style
                                    )
                                }
                            }

                            itemsIndexed(data.ayahs, key = { _, a -> a.verseKey }) { ayahIdx, ayah ->
                                val isActiveAyah = ayahIdx == activePointer.ayahIndex
                                CardSection(
                                    backgroundColor = if (isActiveAyah) colors.primarySoft else colors.surface,
                                    modifier = Modifier.testTag("wbw_ayah_${ayah.verseNumber}")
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
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = if (isActiveAyah) colors.primary else colors.chip
                                            ) {
                                                Text(
                                                    text = "Ayah ${ayah.verseNumber}",
                                                    style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                                                    color = if (isActiveAyah) Color.White else colors.textSecondary,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                            Text(
                                                text = formatMillis(ayah.startMs),
                                                style = QuranTypographyTokens.Caption,
                                                color = colors.textTertiary
                                            )
                                        }

                                        // Right-to-left flowing tappable Arabic words
                                        androidx.compose.runtime.CompositionLocalProvider(
                                            LocalLayoutDirection provides LayoutDirection.Rtl
                                        ) {
                                            FlowRow(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                ayah.words.forEachIndexed { wIdx, word ->
                                                    val isCurrentWord = isActiveAyah && wIdx == activePointer.wordIndex
                                                    val isPastWord = isActiveAyah && wIdx < activePointer.wordIndex

                                                    Surface(
                                                        onClick = {
                                                            seekToMs(word.startMs)
                                                            if (!exoPlayer.isPlaying) {
                                                                runCatching { container.audioController.pause() }
                                                                exoPlayer.play()
                                                            }
                                                        },
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = when {
                                                            isCurrentWord -> colors.primary
                                                            isPastWord -> colors.surface.copy(alpha = 0.85f)
                                                            else -> Color.Transparent
                                                        },
                                                        border = if (isCurrentWord) null else BorderStroke(
                                                            0.6.dp,
                                                            if (isPastWord) colors.primary.copy(alpha = 0.35f)
                                                            else colors.divider.copy(alpha = 0.45f)
                                                        ),
                                                        tonalElevation = 0.dp,
                                                        modifier = Modifier.height(48.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier.padding(horizontal = 10.dp),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(
                                                                text = word.arabic,
                                                                fontFamily = AmiriQuranFamily,
                                                                fontSize = if (isCurrentWord) 25.sp else 23.sp,
                                                                color = when {
                                                                    isCurrentWord -> Color.White
                                                                    isPastWord -> colors.primary
                                                                    else -> colors.textPrimary
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        if (showAyahGloss && ayah.englishLine.isNotBlank()) {
                                            Text(
                                                text = ayah.englishLine,
                                                style = QuranTypographyTokens.Caption,
                                                color = if (isActiveAyah) colors.textPrimary else colors.textSecondary
                                            )
                                        }
                                    }
                                }
                            }

                            item { Spacer(modifier = Modifier.height(12.dp)) }
                        }
                    }
                }
            }
        }
    }

    // Surah Picker Dialog
    if (showSurahPicker) {
        WbwSurahPickerDialog(
            surahs = surahs,
            selectedSurahId = selectedSurahId,
            onSelect = { id ->
                selectedSurahId = id
                showSurahPicker = false
            },
            onDismiss = { showSurahPicker = false }
        )
    }

    // Reciter Picker Dialog
    if (showReciterPicker) {
        val popupColors = colors.asPopup()
        QuranOpaqueDialog(
            onDismissRequest = { showReciterPicker = false },
            extendedColors = popupColors,
            title = { Text("Word-by-Word Reciter", style = QuranTypographyTokens.SectionTitle, color = popupColors.textPrimary) },
            text = {
                LazyColumn(modifier = Modifier.height(340.dp)) {
                    items(WordByWordCatalog.reciters, key = { it.quranComId }) { reciter ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedReciter = reciter
                                    showReciterPicker = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = reciter.quranComId == selectedReciter.quranComId,
                                onClick = {
                                    selectedReciter = reciter
                                    showReciterPicker = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = popupColors.primary)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(reciter.name, style = QuranTypographyTokens.Body, color = popupColors.textPrimary)
                                Text(
                                    "${reciter.style} • ${reciter.arabicName}",
                                    style = QuranTypographyTokens.Caption,
                                    color = popupColors.textSecondary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showReciterPicker = false }) {
                    Text("Close", color = popupColors.textSecondary)
                }
            }
        )
    }

    // Display Options Dialog
    if (showOptionsDialog) {
        val popupColors = colors.asPopup()
        QuranOpaqueDialog(
            onDismissRequest = { showOptionsDialog = false },
            extendedColors = popupColors,
            title = { Text("Display Options", style = QuranTypographyTokens.SectionTitle, color = popupColors.textPrimary) },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = showSpotlight,
                        onClick = { showSpotlight = !showSpotlight },
                        label = { Text("Spotlight Word") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = popupColors.primarySoft,
                            selectedLabelColor = popupColors.primary
                        ),
                        modifier = Modifier.height(48.dp)
                    )
                    FilterChip(
                        selected = showWordTranslation,
                        onClick = { showWordTranslation = !showWordTranslation },
                        label = { Text("Word Meaning") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = popupColors.primarySoft,
                            selectedLabelColor = popupColors.primary
                        ),
                        modifier = Modifier.height(48.dp)
                    )
                    FilterChip(
                        selected = showWordTranslit,
                        onClick = { showWordTranslit = !showWordTranslit },
                        label = { Text("Transliteration") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = popupColors.primarySoft,
                            selectedLabelColor = popupColors.primary
                        ),
                        modifier = Modifier.height(48.dp)
                    )
                    FilterChip(
                        selected = showAyahGloss,
                        onClick = { showAyahGloss = !showAyahGloss },
                        label = { Text("Ayah English") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = popupColors.primarySoft,
                            selectedLabelColor = popupColors.primary
                        ),
                        modifier = Modifier.height(48.dp)
                    )
                    FilterChip(
                        selected = autoScroll,
                        onClick = { autoScroll = !autoScroll },
                        label = { Text("Auto-Scroll") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = popupColors.primarySoft,
                            selectedLabelColor = popupColors.primary
                        ),
                        modifier = Modifier.height(48.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showOptionsDialog = false }) {
                    Text("Done", color = popupColors.primary)
                }
            }
        )
    }

    // Speed Picker Dialog
    if (showSpeedDialog) {
        val popupColors = colors.asPopup()
        val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        QuranOpaqueDialog(
            onDismissRequest = { showSpeedDialog = false },
            extendedColors = popupColors,
            title = { Text("Playback Speed", style = QuranTypographyTokens.SectionTitle, color = popupColors.textPrimary) },
            text = {
                Column {
                    speeds.forEach { spVal ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    speed = spVal
                                    showSpeedDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = kotlin.math.abs(speed - spVal) < 0.01f,
                                onClick = {
                                    speed = spVal
                                    showSpeedDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = popupColors.primary)
                            )
                            Text("${spVal}x", style = QuranTypographyTokens.Body, color = popupColors.textPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedDialog = false }) {
                    Text("Close", color = popupColors.textSecondary)
                }
            }
        )
    }

    // Sleep Timer Dialog
    if (showSleepDialog) {
        val popupColors = colors.asPopup()
        QuranOpaqueDialog(
            onDismissRequest = { showSleepDialog = false },
            extendedColors = popupColors,
            title = { Text("Sleep Timer", style = QuranTypographyTokens.SectionTitle, color = popupColors.textPrimary) },
            text = {
                Column {
                    WbwSleepOption.entries.forEach { opt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    sleepOption = opt
                                    sleepRemainingSec = (opt.minutes ?: 0) * 60
                                    showSleepDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = sleepOption == opt,
                                onClick = {
                                    sleepOption = opt
                                    sleepRemainingSec = (opt.minutes ?: 0) * 60
                                    showSleepDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = popupColors.primary)
                            )
                            Text(opt.label, style = QuranTypographyTokens.Body, color = popupColors.textPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepDialog = false }) {
                    Text("Close", color = popupColors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun SpotlightWordStageCard(
    ayah: RecitationAyah?,
    word: RecitationWord?,
    wordIndex: Int,
    isPlaying: Boolean,
    showTranslation: Boolean,
    showTransliteration: Boolean,
    reciterStyle: String
) {
    val colors = LocalQuranColors.current
    val pulseTransition = rememberInfiniteTransition(label = "wbw_eq")
    val bar1 by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "b1"
    )
    val bar2 by pulseTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(340, easing = LinearEasing), RepeatMode.Reverse),
        label = "b2"
    )
    val bar3 by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(490, easing = LinearEasing), RepeatMode.Reverse),
        label = "b3"
    )

    CardSection(
        backgroundColor = colors.surface,
        modifier = Modifier.testTag("wbw_spotlight_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (ayah != null) {
                        "Ayah ${ayah.verseKey} • Word ${wordIndex + 1}/${ayah.words.size}"
                    } else {
                        reciterStyle
                    },
                    style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primary
                )

                // Subtle live waveform indicator
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        if (isPlaying) bar1 else 0.3f,
                        if (isPlaying) bar2 else 0.55f,
                        if (isPlaying) bar3 else 0.3f
                    ).forEach { h ->
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height((18 * h).dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (isPlaying) colors.primary else colors.divider)
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = word,
                transitionSpec = {
                    (fadeIn(tween(120)) + scaleIn(initialScale = 0.9f, animationSpec = tween(140)))
                        .togetherWith(fadeOut(tween(90)) + scaleOut(targetScale = 1.06f, animationSpec = tween(90)))
                },
                label = "spotlight_word"
            ) { activeWord ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = activeWord?.arabic ?: "بِسْمِ",
                        fontFamily = AmiriFamily,
                        fontSize = 46.sp,
                        lineHeight = 68.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (showTransliteration && !activeWord?.transliteration.isNullOrBlank()) {
                        Text(
                            text = activeWord?.transliteration.orEmpty(),
                            style = QuranTypographyTokens.Body.copy(fontWeight = FontWeight.Medium),
                            color = colors.primary,
                            textAlign = TextAlign.Center
                        )
                    }
                    if (showTranslation && !activeWord?.translation.isNullOrBlank()) {
                        Text(
                            text = activeWord?.translation.orEmpty(),
                            style = QuranTypographyTokens.Caption,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WordByWordControlDeck(
    isPlaying: Boolean,
    enabled: Boolean,
    positionMs: Long,
    durationMs: Long,
    speed: Float,
    repeatMode: WbwRepeatMode,
    ayahRepeatTarget: Int,
    sleepOption: WbwSleepOption,
    sleepRemainingSec: Int,
    onScrubStart: (Float) -> Unit,
    onScrubFinish: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevAyah: () -> Unit,
    onNextAyah: () -> Unit,
    onRewind5s: () -> Unit,
    onForward5s: () -> Unit,
    onCycleRepeat: () -> Unit,
    onCycleAyahLoopCount: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenSleep: () -> Unit
) {
    val colors = LocalQuranColors.current
    val fraction = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    Surface(
        color = colors.surface,
        border = BorderStroke(1.dp, colors.divider),
        tonalElevation = 0.dp,
        shadowElevation = if (colors.isPureWhite) 0.dp else 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Scrubber + time labels
            Slider(
                value = fraction,
                enabled = enabled && durationMs > 0L,
                onValueChange = onScrubStart,
                onValueChangeFinished = onScrubFinish,
                colors = SliderDefaults.colors(
                    thumbColor = colors.primary,
                    activeTrackColor = colors.primary,
                    inactiveTrackColor = colors.chip
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(formatMillis(positionMs), style = QuranTypographyTokens.Caption, color = colors.textSecondary)
                Text(formatMillis(durationMs), style = QuranTypographyTokens.Caption, color = colors.textSecondary)
            }

            // Transport controls row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevAyah, enabled = enabled, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.SkipPrevious, contentDescription = "Previous ayah", tint = colors.textPrimary)
                }
                IconButton(onClick = onRewind5s, enabled = enabled, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.FastRewind, contentDescription = "Rewind 5 seconds", tint = colors.textSecondary)
                }
                Surface(
                    onClick = { if (enabled) onPlayPause() },
                    shape = CircleShape,
                    color = if (enabled) colors.primary else colors.chip,
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("wbw_play_pause_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = if (enabled) Color.White else colors.textTertiary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                IconButton(onClick = onForward5s, enabled = enabled, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.FastForward, contentDescription = "Forward 5 seconds", tint = colors.textSecondary)
                }
                IconButton(onClick = onNextAyah, enabled = enabled, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.SkipNext, contentDescription = "Next ayah", tint = colors.textPrimary)
                }
            }

            // Secondary control strip: Repeat, Loop count, Speed, Sleep Timer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onCycleRepeat,
                    border = BorderStroke(
                        1.dp,
                        if (repeatMode != WbwRepeatMode.OFF) colors.primary else colors.divider
                    ),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(
                        imageVector = if (repeatMode == WbwRepeatMode.AYAH) Icons.Outlined.RepeatOne else Icons.Outlined.Repeat,
                        contentDescription = "Repeat mode",
                        tint = if (repeatMode != WbwRepeatMode.OFF) colors.primary else colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        repeatMode.label,
                        style = QuranTypographyTokens.Caption,
                        color = if (repeatMode != WbwRepeatMode.OFF) colors.primary else colors.textPrimary
                    )
                }

                OutlinedButton(
                    onClick = onCycleAyahLoopCount,
                    border = BorderStroke(
                        1.dp,
                        if (ayahRepeatTarget != 1) colors.primary else colors.divider
                    ),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(
                        text = if (ayahRepeatTarget == 0) "Loop ∞" else "Loop ${ayahRepeatTarget}x",
                        style = QuranTypographyTokens.Caption,
                        color = if (ayahRepeatTarget != 1) colors.primary else colors.textPrimary
                    )
                }

                OutlinedButton(
                    onClick = onOpenSpeed,
                    border = BorderStroke(1.dp, if (speed != 1.0f) colors.primary else colors.divider),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Outlined.Speed, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("${speed}x", style = QuranTypographyTokens.Caption, color = colors.textPrimary)
                }

                OutlinedButton(
                    onClick = onOpenSleep,
                    border = BorderStroke(
                        1.dp,
                        if (sleepOption != WbwSleepOption.OFF) colors.primary else colors.divider
                    ),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Outlined.Bedtime, contentDescription = "Sleep timer", tint = colors.textSecondary, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = when {
                            sleepRemainingSec > 0 -> "${sleepRemainingSec / 60}m"
                            sleepOption == WbwSleepOption.END_OF_SURAH -> "End"
                            else -> "Sleep"
                        },
                        style = QuranTypographyTokens.Caption,
                        color = if (sleepOption != WbwSleepOption.OFF) colors.primary else colors.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun WbwSurahPickerDialog(
    surahs: List<SurahEntity>,
    selectedSurahId: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val popupColors = LocalQuranColors.current.asPopup()
    var query by remember { mutableStateOf("") }
    val filtered = remember(surahs, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) surahs
        else surahs.filter {
            it.id.toString() == q ||
                it.nameTransliteration.lowercase().contains(q) ||
                it.nameEnglish.lowercase().contains(q) ||
                it.nameArabic.contains(q)
        }
    }
    QuranOpaqueDialog(
        onDismissRequest = onDismiss,
        extendedColors = popupColors,
        title = { Text("Choose Surah", style = QuranTypographyTokens.SectionTitle, color = popupColors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search 114 surahs…", color = popupColors.textTertiary) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = popupColors.textSecondary) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear", tint = popupColors.textSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = popupColors.primary,
                        unfocusedBorderColor = popupColors.divider
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.height(340.dp)) {
                    items(filtered, key = { it.id }) { surah ->
                        val isSelected = surah.id == selectedSurahId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(surah.id) }
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${surah.id}. ${surah.nameTransliteration}",
                                    style = QuranTypographyTokens.Body.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (isSelected) popupColors.primary else popupColors.textPrimary
                                )
                                Text(
                                    "${surah.nameEnglish} • ${surah.ayahCount} ayahs",
                                    style = QuranTypographyTokens.Caption,
                                    color = popupColors.textSecondary
                                )
                            }
                            Text(
                                text = surah.nameArabic,
                                fontFamily = AmiriFamily,
                                fontSize = 19.sp,
                                color = if (isSelected) popupColors.primary else popupColors.textPrimary
                            )
                        }
                        HorizontalDivider(color = popupColors.divider)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = popupColors.textSecondary)
            }
        }
    )
}

private fun formatMillis(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}
