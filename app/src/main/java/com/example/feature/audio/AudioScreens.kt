package com.example.feature.audio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.RepeatOne
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppContainer
import com.example.R
import com.example.audio.AudioRepeatMode
import com.example.audio.SleepTimerOption
import com.example.data.download.NetworkCheckResult
import com.example.data.prefs.UserSettings
import com.example.data.quran.SurahEntity
import com.example.data.user.DownloadEntity
import com.example.data.user.DownloadKind
import com.example.data.user.DownloadStatus
import com.example.domain.usecase.ArabicDiacriticsHelper
import com.example.ui.components.ActiveDownloadsCard
import com.example.ui.components.CardSection
import com.example.ui.components.CircleIconButton
import com.example.ui.components.PlaybackSpeedPopupMenu
import com.example.ui.components.QuranCard
import com.example.ui.components.QuranOpaqueBottomSheet
import com.example.ui.components.QuranOpaqueDialog
import com.example.ui.components.QuranPrimaryButton
import com.example.ui.components.QuranSheetDragHandle
import com.example.ui.components.QuranSnackbarHost
import com.example.ui.components.StandardTopBar
import com.example.ui.components.SurahRow
import com.example.ui.components.formatPlaybackSpeed
import com.example.ui.components.appBackdropBrush
import com.example.ui.components.neumorphicBevelBorder
import com.example.ui.components.neumorphicFaceBrush
import com.example.ui.components.quranOuterShadow
import com.example.ui.theme.LocalArabicScript
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioHomeScreen(
    container: AppContainer,
    promptSurahId: Int? = null,
    onBack: () -> Unit,
    onOpenReciters: () -> Unit,
    onOpenPlayer: () -> Unit,
    onOpenDownloads: () -> Unit
) {
    val colors = LocalQuranColors.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val settings by container.preferences.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
    val surahs by container.quranRepository.observeAllSurahs().collectAsStateWithLifecycle(initialValue = emptyList())
    val allDownloads by container.downloadRepository.observeAllDownloads().collectAsStateWithLifecycle(initialValue = emptyList())
    val audioDownloads = remember(allDownloads) {
        allDownloads.filter { it.kind == DownloadKind.AUDIO.name }
    }
    val activeDownloads = remember(allDownloads) {
        allDownloads.filter { it.status == DownloadStatus.DOWNLOADING.name }
    }

    val isArabic = settings.language == "ar"
    val reciter = remember(settings.selectedReciterId) {
        container.catalogRepository.getReciter(settings.selectedReciterId)
    }
    val downloadMap = remember(audioDownloads) { audioDownloads.associateBy { it.packId } }
    var downloadPromptSurah by remember { mutableStateOf<SurahEntity?>(null) }
    var handledInitialPrompt by remember { mutableStateOf(false) }

    LaunchedEffect(promptSurahId, surahs, downloadMap) {
        if (!handledInitialPrompt && promptSurahId != null && promptSurahId in 1..114 && surahs.isNotEmpty()) {
            handledInitialPrompt = true
            val packId = container.downloadRepository.audioPackId(reciter.id, promptSurahId)
            val existingStatus = downloadMap[packId]?.status
            if (existingStatus != DownloadStatus.COMPLETED.name && existingStatus != DownloadStatus.DOWNLOADING.name) {
                downloadPromptSurah = surahs.firstOrNull { it.id == promptSurahId }
            }
        }
    }

    val offlineMsg = stringResource(R.string.offline_download_msg)
    val incompleteMsg = stringResource(R.string.download_incomplete_msg)
    val downloadedAudioBytes = remember(audioDownloads) {
        container.downloadRepository.calculateDownloadedAudioBytes()
    }
    val downloadedCountForReciter = remember(audioDownloads, reciter.id) {
        audioDownloads.count {
            it.packId.startsWith("${reciter.id}:") && it.status == DownloadStatus.COMPLETED.name
        }
    }
    val activeBatchReciters by container.downloadRepository.activeBatchReciters.collectAsStateWithLifecycle()
    val isBatchActiveForReciter = reciter.id in activeBatchReciters

    fun launchBatchDownload(surahIds: List<Int>) {
        container.downloadRepository.startBatchDownload(
            reciter = reciter,
            surahIds = surahIds,
            onFailureMessage = { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }
        )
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
                    title = stringResource(R.string.audio_title),
                    onBack = onBack
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("audio_home_screen")
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(
                    horizontal = QuranDimens.ScreenHorizontalPadding,
                    vertical = 12.dp
                )
            ) {
            if (activeDownloads.isNotEmpty()) {
                item(key = "active_downloads_banner") {
                    ActiveDownloadsCard(
                        activeDownloads = activeDownloads,
                        onCancel = { packId -> container.downloadRepository.cancelDownload(packId) }
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            item {
                Text(
                    text = stringResource(R.string.reciter_label),
                    style = QuranTypographyTokens.Caption,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                CardSection(
                    modifier = Modifier
                        .clickable(onClick = onOpenReciters)
                        .testTag("audio_reciter_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = reciter.displayName(isArabic),
                                style = QuranTypographyTokens.SectionTitle,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "${reciter.displayStyle(isArabic)} • ${reciter.bitrateKbps} kbps",
                                style = QuranTypographyTokens.Caption,
                                color = colors.textSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.textSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                CardSection {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.audio_offline_library),
                                    style = QuranTypographyTokens.SectionTitle,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = stringResource(
                                        R.string.audio_surahs_downloaded_count,
                                        downloadedCountForReciter,
                                        reciter.displayName(isArabic)
                                    ),
                                    style = QuranTypographyTokens.Caption,
                                    color = colors.textSecondary
                                )
                            }
                            if (isBatchActiveForReciter) {
                                TextButton(onClick = {
                                    container.downloadRepository.cancelDownload("batch:${reciter.id}")
                                }) {
                                    Text(stringResource(R.string.action_cancel), color = colors.primary)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { launchBatchDownload((78..114).toList()) },
                                enabled = downloadedCountForReciter < 114,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.divider),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = colors.primarySoft,
                                    contentColor = colors.primary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("audio_download_juz_amma")
                            ) {
                                Text(
                                    text = stringResource(R.string.audio_download_juz_amma),
                                    style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = { launchBatchDownload((1..114).toList()) },
                                enabled = downloadedCountForReciter < 114,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.divider),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = colors.surface,
                                    contentColor = colors.textPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("audio_download_all")
                            ) {
                                Text(
                                    text = stringResource(R.string.audio_download_full_quran),
                                    style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.surah_label),
                    style = QuranTypographyTokens.Caption,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }

            itemsIndexed(surahs, key = { _, s -> s.id }) { index, surah ->
                val packId = container.downloadRepository.audioPackId(reciter.id, surah.id)
                val dl = downloadMap[packId]
                val status = dl?.status

                QuranCard(
                    cornerRadius = 20.dp,
                    modifier = Modifier.padding(bottom = if (index < surahs.lastIndex) 9.dp else 0.dp)
                ) {
                    SurahRow(
                        surah = surah,
                        isArabicUi = isArabic,
                        onClick = {
                            when (status) {
                                DownloadStatus.COMPLETED.name -> {
                                    scope.launch {
                                        val ok = container.audioController.playSurah(surah.id, 1, reciter.id)
                                        if (ok) withContext(Dispatchers.Main) { onOpenPlayer() }
                                    }
                                }
                                DownloadStatus.DOWNLOADING.name -> {
                                    // Already downloading: avoid re-triggering download dialog
                                }
                                else -> {
                                    downloadPromptSurah = surah
                                }
                            }
                        },
                        trailingContent = {
                            when (status) {
                                DownloadStatus.COMPLETED.name -> {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = colors.primarySoft,
                                        border = BorderStroke(1.dp, colors.divider),
                                        tonalElevation = 0.dp
                                    ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = stringResource(R.string.already_downloaded_label),
                                                    tint = colors.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = stringResource(R.string.already_downloaded_label),
                                                    style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.Medium),
                                                    color = colors.primary
                                                )
                                            }
                                        }
                                    }
                                    DownloadStatus.DOWNLOADING.name -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "${dl?.progressPercent ?: 0}%",
                                                style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                                                color = colors.primary
                                            )
                                            CircularProgressIndicator(
                                                progress = { ((dl?.progressPercent ?: 0).coerceIn(5, 100)) / 100f },
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.dp,
                                                color = colors.primary
                                            )
                                            IconButton(
                                                onClick = { container.downloadRepository.cancelDownload(packId) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Close,
                                                    contentDescription = stringResource(R.string.action_cancel),
                                                    tint = colors.textSecondary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    DownloadStatus.PAUSED.name -> {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = colors.primarySoft,
                                            border = BorderStroke(1.dp, colors.divider),
                                            tonalElevation = 0.dp
                                        ) {
                                            Text(
                                                text = stringResource(R.string.audio_paused_pct, dl?.progressPercent ?: 0),
                                                style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.Medium),
                                                color = colors.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    DownloadStatus.FAILED.name -> {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = colors.surface,
                                            border = BorderStroke(1.dp, colors.divider),
                                            tonalElevation = 0.dp
                                        ) {
                                            Text(
                                                text = stringResource(R.string.action_retry),
                                                style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.Medium),
                                                color = colors.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    else -> {
                                        Icon(
                                            imageVector = Icons.Outlined.CloudDownload,
                                            contentDescription = stringResource(R.string.download_action),
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                        },
                        modifier = Modifier.testTag("audio_surah_${surah.id}")
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
                CardSection {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(
                                R.string.downloaded_audio_size,
                                formatBytesReadable(downloadedAudioBytes)
                            ),
                            style = QuranTypographyTokens.Body,
                            color = colors.textPrimary
                        )
                        TextButton(
                            onClick = onOpenDownloads,
                            modifier = Modifier.testTag("audio_manage_downloads")
                        ) {
                            Text(
                                text = stringResource(R.string.manage_label),
                                style = QuranTypographyTokens.Label,
                                color = colors.primary
                            )
                        }
                    }
                }
            }
        }
        }
    }

    downloadPromptSurah?.let { surah ->
        val packId = container.downloadRepository.audioPackId(reciter.id, surah.id)
        val liveStatus = downloadMap[packId]?.status
        if (liveStatus == DownloadStatus.COMPLETED.name || liveStatus == DownloadStatus.DOWNLOADING.name) {
            downloadPromptSurah = null
        } else {
            val approxMb = ((surah.ayahCount * 160L * (reciter.bitrateKbps / 128.0)) / 1024.0).coerceAtLeast(0.2)
            val sizeText = "%.1f MB".format(approxMb)
            QuranOpaqueBottomSheet(
                onDismissRequest = { downloadPromptSurah = null },
                extendedColors = colors.asPopup()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .testTag("audio_download_sheet"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuranSheetDragHandle()
                    val activeScript = LocalArabicScript.current
                    Text(
                        text = stringResource(
                            R.string.download_surah_title,
                            if (isArabic) ArabicDiacriticsHelper.formatForScript(surah.nameArabic, activeScript) else surah.nameTransliteration,
                            sizeText
                        ),
                        style = QuranTypographyTokens.SectionTitle,
                        color = colors.textPrimary
                    )
                    Text(
                        text = reciter.displayName(isArabic),
                        style = QuranTypographyTokens.Body,
                        color = colors.textSecondary
                    )
                    val buttonLabel = if (liveStatus == DownloadStatus.PAUSED.name) {
                        stringResource(R.string.action_resume)
                    } else if (liveStatus == DownloadStatus.FAILED.name) {
                        stringResource(R.string.action_retry)
                    } else {
                        stringResource(R.string.download_action)
                    }
                    QuranPrimaryButton(
                        text = buttonLabel,
                        onClick = {
                            downloadPromptSurah = null
                            container.downloadRepository.startSurahDownload(
                                reciter = reciter,
                                surahId = surah.id,
                                onFailureMessage = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("audio_confirm_download")
                    )
                    if (liveStatus == DownloadStatus.PAUSED.name || liveStatus == DownloadStatus.FAILED.name) {
                        TextButton(
                            onClick = {
                                scope.launch {
                                    container.downloadRepository.deleteAudioPack(packId)
                                    downloadPromptSurah = null
                                }
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(stringResource(R.string.action_delete), color = colors.textSecondary)
                        }
                    }
                    TextButton(
                        onClick = { downloadPromptSurah = null },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
fun AudioPlayerScreen(
    container: AppContainer,
    onMinimize: () -> Unit
) {
    val colors = LocalQuranColors.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val audioState by container.audioController.state.collectAsStateWithLifecycle()
    val settings by container.preferences.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
    val nextNotDownloadedMsg = stringResource(R.string.next_surah_not_downloaded)

    LaunchedEffect(Unit) {
        container.audioController.messages.collect { msg ->
            if (msg == "Next surah is not downloaded.") {
                snackbarHostState.showSnackbar(nextNotDownloadedMsg)
            } else {
                snackbarHostState.showSnackbar(msg)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackdropBrush())
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { QuranSnackbarHost(snackbarHostState) },
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("audio_player_screen")
        ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = QuranDimens.ScreenHorizontalPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(QuranDimens.TopBarHeight),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircleIconButton(
                    icon = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.action_close),
                    onClick = onMinimize
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = audioState.surahName,
                        style = QuranTypographyTokens.SectionTitle,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = audioState.reciterName,
                        style = QuranTypographyTokens.Caption,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                CircleIconButton(
                    icon = Icons.Filled.Stop,
                    contentDescription = "Stop",
                    onClick = {
                        container.audioController.stop()
                        onMinimize()
                    },
                    modifier = Modifier.testTag("audio_player_stop")
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Current Ayah Soft Neumorphic card
            val isNeuCard = colors.isNeumorphic
            val cardBorder = when {
                colors.isRainGlass -> BorderStroke(0.9.dp, Color(0x528BB8F0))
                colors.isDayNight -> BorderStroke(0.9.dp, colors.divider)
                isNeuCard -> neumorphicBevelBorder(isDark = colors.isDark, width = 1.dp)
                else -> BorderStroke(0.9.dp, colors.divider)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .then(
                        if (isNeuCard) {
                            Modifier.quranOuterShadow(cornerRadius = 24.dp, isDark = colors.isDark)
                        } else {
                            Modifier
                        }
                    )
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surface,
                    border = cardBorder,
                    shadowElevation = if (colors.isClassic) 2.dp else 0.dp,
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                when {
                                    isNeuCard -> Modifier.background(neumorphicFaceBrush(colors))
                                    !colors.isAtmospheric -> Modifier.background(colors.surface)
                                    else -> Modifier
                                }
                            )
                            .padding(20.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val activeScript = LocalArabicScript.current
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.primary.copy(alpha = if (colors.isDark) 0.14f else 0.08f),
                            border = BorderStroke(0.9.dp, colors.primary.copy(alpha = if (colors.isDark) 0.32f else 0.22f)),
                            tonalElevation = 0.dp
                        ) {
                            val looksArabic = audioState.surahName.any { it in '\u0600'..'\u06FF' }
                            Text(
                                text = audioState.surahName,
                                style = if (looksArabic) {
                                    QuranTypographyTokens.calligraphy(activeScript).copy(
                                        fontSize = androidx.compose.ui.unit.TextUnit(24f, androidx.compose.ui.unit.TextUnitType.Sp),
                                        lineHeight = androidx.compose.ui.unit.TextUnit(36f, androidx.compose.ui.unit.TextUnitType.Sp)
                                    )
                                } else {
                                    QuranTypographyTokens.SectionTitle
                                },
                                color = colors.primary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (audioState.currentAyahText.isEmpty()) "—" else ArabicDiacriticsHelper.formatForScript(audioState.currentAyahText, activeScript),
                            style = QuranTypographyTokens.quranText(26, activeScript),
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "${audioState.surahId}:${audioState.currentAyahNumber} / ${audioState.totalAyahsInSurah}",
                            style = QuranTypographyTokens.Caption,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Progress Slider within current ayah/surah
            val dur = audioState.durationMs.coerceAtLeast(1L)
            val pos = audioState.currentPositionMs.coerceIn(0L, dur)
            Slider(
                value = pos.toFloat() / dur.toFloat(),
                onValueChange = { frac ->
                    container.audioController.seekToPosition((frac * dur).toLong())
                },
                colors = SliderDefaults.colors(
                    thumbColor = colors.primary,
                    activeTrackColor = colors.primary,
                    inactiveTrackColor = colors.divider
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(formatDurationMs(pos), style = QuranTypographyTokens.Caption, color = colors.textSecondary)
                Text(formatDurationMs(dur), style = QuranTypographyTokens.Caption, color = colors.textSecondary)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Playback controls row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(onClick = { container.audioController.cycleRepeatMode() }) {
                        Icon(
                            imageVector = if (audioState.repeatMode == AudioRepeatMode.AYAH) {
                                Icons.Outlined.RepeatOne
                            } else {
                                Icons.Outlined.Repeat
                            },
                            contentDescription = "Repeat",
                            tint = if (audioState.repeatMode == AudioRepeatMode.OFF) colors.textSecondary else colors.primary
                        )
                    }
                    Text(
                        text = audioState.repeatMode.name.lowercase().replaceFirstChar { it.uppercase() },
                        style = QuranTypographyTokens.Caption,
                        color = colors.textSecondary
                    )
                }

                IconButton(
                    onClick = { container.audioController.previousAyah() },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SkipPrevious,
                        contentDescription = "Previous ayah",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .then(
                            if (isNeuCard) {
                                Modifier.quranOuterShadow(cornerRadius = 32.dp, isDark = false, alpha = 0.16f)
                            } else {
                                Modifier
                            }
                        )
                ) {
                    Surface(
                        onClick = { container.audioController.togglePlayPause() },
                        shape = CircleShape,
                        color = colors.primaryDark,
                        border = BorderStroke(1.dp, colors.primaryDark),
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("audio_player_play_pause")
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
                                imageVector = if (audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = stringResource(R.string.reader_play),
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { container.audioController.nextAyah() },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SkipNext,
                        contentDescription = "Next ayah",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }

                var showSpeedMenu by remember { mutableStateOf(false) }
                Box {
                    TextButton(
                        onClick = { showSpeedMenu = true },
                        modifier = Modifier
                            .size(width = 64.dp, height = 48.dp)
                            .testTag("audio_player_speed_button")
                    ) {
                        Text(
                            text = formatPlaybackSpeed(audioState.speed),
                            style = QuranTypographyTokens.Label,
                            color = colors.primary
                        )
                    }
                    PlaybackSpeedPopupMenu(
                        expanded = showSpeedMenu,
                        selectedSpeed = audioState.speed,
                        onSelectSpeed = { speed -> container.audioController.setSpeed(speed) },
                        onDismiss = { showSpeedMenu = false },
                        extendedColors = colors.asPopup(),
                        testTagPrefix = "audio_speed_popup"
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Hifz Loop, Ayah Repeat Count & Sleep Timer row
            var showSleepPicker by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = { container.audioController.cycleAyahRepeatCount() },
                    shape = RoundedCornerShape(14.dp),
                    color = if (audioState.ayahRepeatTarget > 1) colors.primarySoft else colors.surface,
                    border = BorderStroke(0.9.dp, if (audioState.ayahRepeatTarget > 1) colors.primary else colors.divider),
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("audio_repeat_count_button")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Text(
                            text = if (audioState.ayahRepeatTarget <= 1) "Repeat: 1x" else "Repeat: ${audioState.ayahRepeatTarget}x",
                            style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                            color = if (audioState.ayahRepeatTarget > 1) colors.primary else colors.textPrimary,
                            maxLines = 1
                        )
                    }
                }

                val abLabel = when {
                    audioState.loopStartAyah != null && audioState.loopEndAyah != null -> "A-B: ${audioState.loopStartAyah}–${audioState.loopEndAyah}"
                    audioState.loopStartAyah != null -> "A: ${audioState.loopStartAyah} → B?"
                    else -> "A-B Loop"
                }
                val abActive = audioState.loopStartAyah != null
                Surface(
                    onClick = { container.audioController.toggleABLoopMarker() },
                    shape = RoundedCornerShape(14.dp),
                    color = if (abActive) colors.primarySoft else colors.surface,
                    border = BorderStroke(0.9.dp, if (abActive) colors.primary else colors.divider),
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("audio_ab_loop_button")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Text(
                            text = abLabel,
                            style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                            color = if (abActive) colors.primary else colors.textPrimary,
                            maxLines = 1
                        )
                    }
                }

                val sleepActive = audioState.sleepTimerOption != SleepTimerOption.OFF
                val sleepLabel = when {
                    audioState.sleepTimerRemainingSec > 0 -> {
                        val m = audioState.sleepTimerRemainingSec / 60
                        val s = audioState.sleepTimerRemainingSec % 60
                        String.format("%02d:%02d", m, s)
                    }
                    audioState.sleepTimerOption == SleepTimerOption.END_OF_SURAH -> "End Surah"
                    else -> "Sleep: Off"
                }
                Surface(
                    onClick = { showSleepPicker = true },
                    shape = RoundedCornerShape(14.dp),
                    color = if (sleepActive) colors.primarySoft else colors.surface,
                    border = BorderStroke(0.9.dp, if (sleepActive) colors.primary else colors.divider),
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("audio_sleep_timer_button")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Text(
                            text = sleepLabel,
                            style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                            color = if (sleepActive) colors.primary else colors.textPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            if (showSleepPicker) {
                com.example.ui.components.QuranOpaqueDialog(
                    onDismissRequest = { showSleepPicker = false },
                    title = {
                        Text(
                            text = "Sleep Timer",
                            style = QuranTypographyTokens.SectionTitle,
                            color = colors.textPrimary
                        )
                    },
                    text = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("audio_sleep_timer_dialog"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SleepTimerOption.entries.forEach { option ->
                                val selected = audioState.sleepTimerOption == option
                                Surface(
                                    onClick = {
                                        container.audioController.setSleepTimer(option)
                                        showSleepPicker = false
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) colors.primarySoft else colors.background,
                                    border = BorderStroke(0.9.dp, if (selected) colors.primary else colors.divider),
                                    tonalElevation = 0.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = option.label,
                                            style = QuranTypographyTokens.Body,
                                            color = if (selected) colors.primary else colors.textPrimary
                                        )
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showSleepPicker = false }) {
                            Text(stringResource(R.string.action_close), color = colors.primary)
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            CardSection {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.follow_in_reader),
                        style = QuranTypographyTokens.Body,
                        color = colors.textPrimary
                    )
                    Switch(
                        checked = settings.followAudioInReader,
                        onCheckedChange = { v -> scope.launch { container.preferences.setFollowAudioInReader(v) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.primary)
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = colors.divider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.auto_advance_surah),
                        style = QuranTypographyTokens.Body,
                        color = colors.textPrimary
                    )
                    Switch(
                        checked = settings.autoPlay,
                        onCheckedChange = { v -> scope.launch { container.preferences.setAutoPlay(v) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.primary)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
        }
    }
}

@Composable
fun ReciterScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val colors = LocalQuranColors.current
    val scope = rememberCoroutineScope()
    val settings by container.preferences.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
    val downloads by container.downloadRepository.observeAudioDownloads().collectAsStateWithLifecycle(initialValue = emptyList())
    val reciters = remember { container.catalogRepository.getReciters() }
    val isArabic = settings.language == "ar"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackdropBrush())
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                StandardTopBar(
                    title = stringResource(R.string.reciter_label),
                    onBack = onBack
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("reciter_screen")
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(reciters, key = { it.id }) { reciter ->
                    val selected = reciter.id == settings.selectedReciterId
                    val downloadedCount = downloads.count {
                        it.packId.startsWith("${reciter.id}:") && it.status == DownloadStatus.COMPLETED.name
                    }
                    val isDownloadingAny = downloads.any {
                        it.packId.startsWith("${reciter.id}:") && it.status == DownloadStatus.DOWNLOADING.name
                    }
                    QuranCard(
                        onClick = {
                            scope.launch {
                                container.preferences.setReciterId(reciter.id)
                                withContext(Dispatchers.Main) { onBack() }
                            }
                        },
                        containerColor = if (selected) colors.primarySoft else colors.surface,
                        borderColor = if (selected) colors.primary else colors.divider
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = reciter.displayName(isArabic),
                                    style = QuranTypographyTokens.Body,
                                    color = colors.textPrimary
                                )
                                val detailSuffix = when {
                                    isDownloadingAny -> stringResource(R.string.downloading_active_title)
                                    downloadedCount > 0 -> "${stringResource(R.string.already_downloaded_label)} ($downloadedCount)"
                                    else -> "${reciter.bitrateKbps} kbps"
                                }
                                Text(
                                    text = "${reciter.displayStyle(isArabic)} • $detailSuffix",
                                    style = QuranTypographyTokens.Caption,
                                    color = if (downloadedCount > 0 || isDownloadingAny) colors.primary else colors.textSecondary
                                )
                            }
                            if (selected) {
                                Icon(Icons.Outlined.Check, contentDescription = null, tint = colors.primary)
                            } else if (downloadedCount > 0) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = colors.primary)
                            } else if (isDownloadingAny) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.primary)
                            } else {
                                Icon(Icons.Outlined.CloudDownload, contentDescription = null, tint = colors.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DownloadsScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val colors = LocalQuranColors.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val allDownloads by container.downloadRepository.observeAllDownloads().collectAsStateWithLifecycle(initialValue = emptyList())
    val visibleDownloads = remember(allDownloads) {
        allDownloads.filter {
            it.status == DownloadStatus.DOWNLOADING.name ||
                it.status == DownloadStatus.PAUSED.name ||
                it.status == DownloadStatus.FAILED.name ||
                it.status == DownloadStatus.COMPLETED.name
        }
    }
    var confirmDeletePack by remember { mutableStateOf<DownloadEntity?>(null) }
    var showClearAllConfirm by remember { mutableStateOf(false) }
    var bundledBytes by remember { mutableStateOf(container.downloadRepository.calculateInstalledPagesSizeBytes()) }
    LaunchedEffect(Unit) {
        bundledBytes = container.downloadRepository.getBundledPagesAndDbSizeBytes()
    }
    val audioBytes = remember(allDownloads) { container.downloadRepository.calculateDownloadedAudioBytes() }
    val packsBytes = remember(allDownloads) { container.downloadRepository.calculateDownloadedPacksBytes(allDownloads) }
    val offlineMsg = stringResource(R.string.offline_download_msg)
    val incompleteMsg = stringResource(R.string.download_incomplete_msg)

    fun retryOrResumeItem(item: DownloadEntity) {
        container.downloadRepository.resumeOrRetryDownload(
            item = item,
            onFailureMessage = { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }
        )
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
                    title = stringResource(R.string.downloads_title),
                    onBack = onBack
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("downloads_screen")
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "storage_summary_card") {
                    CardSection {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                    Icon(
                                        imageVector = Icons.Outlined.Storage,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.storage_title),
                                        style = QuranTypographyTokens.SectionTitle,
                                        color = colors.textPrimary
                                    )
                                }
                                if (visibleDownloads.isNotEmpty()) {
                                    TextButton(onClick = { showClearAllConfirm = true }) {
                                        Text(stringResource(R.string.clear_all_label), color = colors.primary)
                                    }
                                }
                            }
                            val totalStorageBytes = (bundledBytes + audioBytes + packsBytes).coerceAtLeast(1L)
                            val bundledFrac = (bundledBytes.toFloat() / totalStorageBytes.toFloat()).coerceIn(0.04f, 1f)
                            val audioFrac = (audioBytes.toFloat() / totalStorageBytes.toFloat()).coerceIn(0f, 1f)
                            val packsFrac = (packsBytes.toFloat() / totalStorageBytes.toFloat()).coerceIn(0f, 1f)
                            Text(
                                text = "Total Offline Footprint: ${formatBytesReadable(bundledBytes + audioBytes + packsBytes)}",
                                style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(colors.divider.copy(alpha = 0.45f)),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(bundledFrac)
                                        .fillMaxSize()
                                        .background(colors.primary)
                                )
                                if (audioBytes > 0L) {
                                    Box(
                                        modifier = Modifier
                                            .weight(audioFrac.coerceAtLeast(0.03f))
                                            .fillMaxSize()
                                            .background(Color(0xFF0EA5E9))
                                    )
                                }
                                if (packsBytes > 0L) {
                                    Box(
                                        modifier = Modifier
                                            .weight(packsFrac.coerceAtLeast(0.03f))
                                            .fillMaxSize()
                                            .background(Color(0xFFF59E0B))
                                    )
                                }
                            }
                            Text(
                                text = "Bundled Qur'an & 604 Pages: ${formatBytesReadable(bundledBytes)}",
                                style = QuranTypographyTokens.Caption,
                                color = colors.textSecondary
                            )
                            Text(
                                text = "Downloaded Audio: ${formatBytesReadable(audioBytes)} • Translations & Tafsirs: ${formatBytesReadable(packsBytes)}",
                                style = QuranTypographyTokens.Caption,
                                color = colors.textSecondary
                            )
                        }
                    }
                }

                item(key = "ultra_hd_pages_header") {
                    Text(
                        text = "Ultra HD Mushaf Pages (All 3 Scripts)",
                        style = QuranTypographyTokens.SectionTitle,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(
                    items = com.example.data.prefs.ArabicScript.entries,
                    key = { "hd_script_${it.id}" }
                ) { script ->
                    val packId = com.example.data.quran.HdPageManager.packIdForScript(script)
                    val hdVersion by container.hdPageManager.cachedVersion.collectAsStateWithLifecycle()
                    val hdCachedCount = remember(hdVersion, script) {
                        container.hdPageManager.cachedCount(script)
                    }
                    val hdSizeBytes = remember(hdVersion, script) {
                        container.hdPageManager.cachedSizeBytes(script)
                    }
                    val hdItem = allDownloads.firstOrNull {
                        it.kind == DownloadKind.HD_PAGES.name && it.packId == packId
                    }
                    val totalForScript = com.example.data.quran.HdPageManager.totalPagesFor(script)
                    val hdDownloading = hdItem?.status == DownloadStatus.DOWNLOADING.name
                    val hdComplete = hdItem?.status == DownloadStatus.COMPLETED.name ||
                        hdCachedCount >= totalForScript
                    val scriptTitle = when (script) {
                        com.example.data.prefs.ArabicScript.INDOPAK -> "Indo-Pak 13-Line Mushaf (847 Pages)"
                        com.example.data.prefs.ArabicScript.IMLAEI -> "Imla'i Standard HD Pages"
                        com.example.data.prefs.ArabicScript.UTHMANI -> "Rasm Uthmani HD Pages (1920px)"
                    }
                    val scriptSubDefault = when (script) {
                        com.example.data.prefs.ArabicScript.INDOPAK -> "Authentic 30-Juz 13-line Mushaf PDFs (~48 MB offline)"
                        com.example.data.prefs.ArabicScript.IMLAEI -> "Pre-render 604 Standard Modern Arabic HD pages offline"
                        com.example.data.prefs.ArabicScript.UTHMANI -> "Crystal-clear 1920px Madani calligraphy (~95 MB)"
                    }
                    QuranCard(
                        containerColor = if (hdDownloading) colors.primarySoft else colors.surface,
                        borderColor = if (hdDownloading || hdComplete) colors.primary else colors.divider
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = scriptTitle,
                                        style = QuranTypographyTokens.Body,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = when {
                                            hdDownloading -> "Downloading $totalForScript-page Mushaf (${hdItem?.progressPercent ?: 0}%)"
                                            hdComplete -> "All $totalForScript pages ready offline (${formatBytesReadable(hdSizeBytes)})"
                                            hdCachedCount > 0 -> "$hdCachedCount / $totalForScript pages cached (${formatBytesReadable(hdSizeBytes)})"
                                            else -> scriptSubDefault
                                        },
                                        style = QuranTypographyTokens.Caption,
                                        color = if (hdDownloading || hdComplete) colors.primary else colors.textSecondary
                                    )
                                }
                                when {
                                    hdDownloading -> {
                                        TextButton(onClick = {
                                            container.downloadRepository.cancelDownload(packId)
                                        }) {
                                            Text(stringResource(R.string.action_cancel), color = colors.primary)
                                        }
                                    }
                                    hdComplete -> {
                                        IconButton(onClick = {
                                            scope.launch {
                                                container.downloadRepository.deleteHdPagesPack(script)
                                                snackbarHostState.showSnackbar("$scriptTitle cache cleared.")
                                            }
                                        }) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = stringResource(R.string.action_delete),
                                                tint = colors.textSecondary
                                            )
                                        }
                                    }
                                    else -> {
                                        TextButton(onClick = {
                                            container.downloadRepository.startHdPagesDownload(script) { msg ->
                                                scope.launch { snackbarHostState.showSnackbar(msg) }
                                            }
                                        }) {
                                            Text(
                                                text = if (hdCachedCount > 0) stringResource(R.string.action_resume) else stringResource(R.string.download_action),
                                                color = colors.primary
                                            )
                                        }
                                    }
                                }
                            }
                            if (hdDownloading) {
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { (hdItem?.progressPercent ?: 0).coerceIn(0, 100) / 100f },
                                    color = colors.primary,
                                    trackColor = colors.surface,
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                            }
                        }
                    }
                }

                if (visibleDownloads.isEmpty()) {
                    item(key = "downloads_empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No downloaded packs yet.",
                                style = QuranTypographyTokens.Body,
                                color = colors.textSecondary
                            )
                        }
                    }
                } else {
                    items(visibleDownloads, key = { "${it.kind}_${it.packId}" }) { item ->
                        val isDownloading = item.status == DownloadStatus.DOWNLOADING.name
                        val isPaused = item.status == DownloadStatus.PAUSED.name
                        val isFailed = item.status == DownloadStatus.FAILED.name
                        QuranCard(
                            containerColor = if (isDownloading) colors.primarySoft else colors.surface,
                            borderColor = if (isDownloading) colors.primary else colors.divider
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = QuranTypographyTokens.Body,
                                            color = colors.textPrimary
                                        )
                                        val kindLabel = item.kind.lowercase().replaceFirstChar { it.uppercase() }
                                        val statusText = when {
                                            isDownloading -> stringResource(R.string.downloading_status_pct, item.progressPercent.coerceIn(0, 100))
                                            isPaused -> "$kindLabel • ${stringResource(R.string.audio_paused_pct, item.progressPercent.coerceIn(0, 99))}"
                                            isFailed -> "$kindLabel • ${stringResource(R.string.audio_failed_label)}"
                                            else -> "$kindLabel • ${formatBytesReadable(item.sizeBytes)} • ${stringResource(R.string.already_downloaded_label)}"
                                        }
                                        Text(
                                            text = statusText,
                                            style = QuranTypographyTokens.Caption,
                                            color = if (isDownloading || isPaused || isFailed) colors.primary else colors.textSecondary
                                        )
                                    }
                                    if (isDownloading) {
                                        TextButton(onClick = { container.downloadRepository.cancelDownload(item.packId) }) {
                                            Text(stringResource(R.string.action_cancel), color = colors.primary)
                                        }
                                    } else {
                                        if (isPaused || isFailed) {
                                            TextButton(onClick = { retryOrResumeItem(item) }) {
                                                Text(
                                                    text = if (isPaused) stringResource(R.string.action_resume) else stringResource(R.string.action_retry),
                                                    color = colors.primary
                                                )
                                            }
                                        }
                                        IconButton(onClick = { confirmDeletePack = item }) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = stringResource(R.string.action_delete),
                                                tint = colors.textSecondary
                                            )
                                        }
                                    }
                                }
                                if (isDownloading || isPaused) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { (item.progressPercent.coerceIn(0, 100)) / 100f },
                                        color = colors.primary,
                                        trackColor = colors.surface,
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    confirmDeletePack?.let { pack ->
        val popupColors = colors.asPopup()
        QuranOpaqueDialog(
            onDismissRequest = { confirmDeletePack = null },
            extendedColors = popupColors,
            title = { Text(pack.title, style = QuranTypographyTokens.SectionTitle, color = popupColors.textPrimary) },
            text = { Text(stringResource(R.string.delete_audio_confirm), style = QuranTypographyTokens.Body, color = popupColors.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        when (pack.kind) {
                            DownloadKind.AUDIO.name -> container.downloadRepository.deleteAudioPack(pack.packId)
                            DownloadKind.HD_PAGES.name -> {
                                val script = com.example.data.quran.HdPageManager.scriptForPackId(pack.packId)
                                    ?: com.example.data.prefs.ArabicScript.UTHMANI
                                container.downloadRepository.deleteHdPagesPack(script)
                            }
                            else -> container.catalogRepository.getPack(pack.packId)?.let {
                                container.downloadRepository.deleteTranslationPack(it)
                            }
                        }
                        confirmDeletePack = null
                    }
                }) {
                    Text(stringResource(R.string.action_delete), color = popupColors.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeletePack = null }) {
                    Text(stringResource(R.string.action_cancel), color = popupColors.textSecondary)
                }
            }
        )
    }

    if (showClearAllConfirm) {
        val popupColors = colors.asPopup()
        QuranOpaqueDialog(
            onDismissRequest = { showClearAllConfirm = false },
            extendedColors = popupColors,
            title = { Text("Clear all downloads?", style = QuranTypographyTokens.SectionTitle, color = popupColors.textPrimary) },
            text = {
                Text(
                    text = "Remove downloaded audio (${formatBytesReadable(audioBytes)}) and offline translations/tafsirs (${formatBytesReadable(packsBytes)})? Bundled Qur'an text and 604 pages remain offline.",
                    style = QuranTypographyTokens.Body,
                    color = popupColors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        container.audioController.stop()
                        container.downloadRepository.clearAllAudioCache()
                        container.downloadRepository.clearAllDownloadedPacks()
                        showClearAllConfirm = false
                        snackbarHostState.showSnackbar("All downloaded packs cleared.")
                    }
                }) {
                    Text(stringResource(R.string.action_delete), color = popupColors.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllConfirm = false }) {
                    Text(stringResource(R.string.action_cancel), color = popupColors.textSecondary)
                }
            }
        )
    }
}

fun formatBytesReadable(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return "%.0f KB".format(kb)
    val mb = kb / 1024.0
    return "%.1f MB".format(mb)
}

private fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    return "%d:%02d".format(m, s)
}
