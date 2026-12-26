package com.example.feature.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChromeReaderMode
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.VolumeUp
import com.example.ui.components.PlaybackSpeedCompactPopup
import com.example.ui.components.formatPlaybackSpeed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.prefs.ArabicScript
import com.example.data.quran.AyahEntity
import com.example.data.quran.AyahWithTranslation
import com.example.data.quran.SurahEntity
import com.example.domain.model.TranslationPack
import com.example.domain.model.formatNumber
import com.example.domain.usecase.ArabicDiacriticsHelper
import com.example.feature.settings.ArabicScriptPickerDialog
import com.example.ui.components.QuranOpaqueBottomSheet
import com.example.ui.components.QuranOpaqueDialog
import com.example.ui.components.QuranPrimaryButton
import com.example.ui.components.QuranSheetDragHandle
import com.example.ui.components.SurahRow
import com.example.ui.theme.AmiriFamily
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalArabicScript
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderMoreBottomSheet(
    state: ReaderUiState,
    isNightMode: Boolean = false,
    onDismiss: () -> Unit,
    onToggleBookmark: () -> Unit,
    onAddNote: () -> Unit,
    onShare: () -> Unit,
    onCopyText: () -> Unit,
    onOpenTranslation: () -> Unit,
    onOpenTafsir: () -> Unit,
    onToggleNightMode: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGoToPage: () -> Unit,
    onOpenJumpToSurah: () -> Unit,
    onTogglePageView: () -> Unit,
    onSelectArabicScript: (ArabicScript) -> Unit = {},
    onToggleHifzMode: () -> Unit = {},
    onToggleTajweedHints: () -> Unit = {},
    playbackSpeed: Float = state.settings.playbackSpeed,
    onSelectPlaybackSpeed: (Float) -> Unit = {}
) {
    val baseColors = LocalQuranColors.current
    val colors = baseColors.forReaderOverlay(isNightMode)
    val context = LocalContext.current
    val isArabic = state.settings.language == "ar"
    val activeScript = state.settings.arabicScript
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showScriptPicker by remember { mutableStateOf(false) }
    var showSpeedPopup by remember { mutableStateOf(false) }
    val assetName = "file:///android_asset/pages/page${state.currentPage.toString().padStart(3, '0')}.png"
    val surahName = state.currentSurah?.let {
        if (isArabic) ArabicDiacriticsHelper.formatForScript(it.nameArabic, activeScript) else it.nameTransliteration
    } ?: ""

    QuranOpaqueBottomSheet(
        onDismissRequest = onDismiss,
        extendedColors = colors,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
                .testTag("reader_more_sheet")
        ) {
            QuranSheetDragHandle()
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.paper),
                    contentAlignment = Alignment.Center
                ) {
                    if (activeScript == ArabicScript.UTHMANI) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(assetName).size(120, 200).build(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                    } else {
                        Text(
                            text = formatNumber(
                                com.example.data.quran.IndoPakPageCatalog.displayPageNumber(state.currentPage, activeScript),
                                isArabic
                            ),
                            style = QuranTypographyTokens.arabicListName(activeScript),
                            color = colors.textPrimary,
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = surahName,
                        style = if (isArabic) QuranTypographyTokens.arabicListName(activeScript) else QuranTypographyTokens.SectionTitle,
                        color = colors.textPrimary
                    )
                    Text(
                        text = stringResource(
                            R.string.page_juz_short,
                            com.example.data.quran.IndoPakPageCatalog.displayPageNumber(state.currentPage, activeScript),
                            state.currentJuz
                        ),
                        style = QuranTypographyTokens.Caption,
                        color = colors.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 4x2 Action Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReaderGridTile(
                    icon = if (state.isPageBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    label = stringResource(R.string.sheet_bookmark),
                    active = state.isPageBookmarked,
                    onClick = onToggleBookmark,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_tile_bookmark")
                )
                ReaderGridTile(
                    icon = Icons.Outlined.EditNote,
                    label = stringResource(R.string.sheet_add_note),
                    onClick = onAddNote,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_tile_note")
                )
                ReaderGridTile(
                    icon = Icons.Outlined.Share,
                    label = stringResource(R.string.sheet_share),
                    onClick = onShare,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_tile_share")
                )
                ReaderGridTile(
                    icon = Icons.Outlined.ContentCopy,
                    label = stringResource(R.string.sheet_copy_text),
                    onClick = onCopyText,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_tile_copy")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReaderGridTile(
                    icon = Icons.Outlined.Language,
                    label = stringResource(R.string.sheet_translation),
                    onClick = onOpenTranslation,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_tile_translation")
                )
                ReaderGridTile(
                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                    label = stringResource(R.string.sheet_tafsir),
                    onClick = onOpenTafsir,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_tile_tafsir")
                )
                val nightStatus = if (state.settings.nightMode) "On" else "Off"
                ReaderGridTile(
                    icon = Icons.Outlined.DarkMode,
                    label = "${stringResource(R.string.sheet_night_mode)} ($nightStatus)",
                    active = state.settings.nightMode,
                    onClick = onToggleNightMode,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_tile_night_mode")
                )
                ReaderGridTile(
                    icon = Icons.Outlined.Settings,
                    label = stringResource(R.string.sheet_settings),
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_tile_settings")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = colors.divider)

            ReaderSheetListRow(
                icon = Icons.Outlined.GridView,
                label = stringResource(R.string.sheet_go_to_page),
                value = formatNumber(
                    com.example.data.quran.IndoPakPageCatalog.displayPageNumber(state.currentPage, activeScript),
                    isArabic
                ),
                onClick = onOpenGoToPage,
                modifier = Modifier.testTag("sheet_row_go_to_page")
            )
            HorizontalDivider(color = colors.divider)
            ReaderSheetListRow(
                icon = Icons.Outlined.Headphones,
                label = stringResource(R.string.sheet_jump_to_surah),
                value = null,
                onClick = onOpenJumpToSurah,
                modifier = Modifier.testTag("sheet_row_jump_surah")
            )
            HorizontalDivider(color = colors.divider)
            ReaderSheetListRow(
                icon = Icons.Outlined.ChromeReaderMode,
                label = stringResource(R.string.sheet_page_view),
                value = if (state.settings.twoPageLandscape) {
                    stringResource(R.string.page_view_two)
                } else {
                    stringResource(R.string.page_view_single)
                },
                onClick = onTogglePageView,
                modifier = Modifier.testTag("sheet_row_page_view")
            )
            HorizontalDivider(color = colors.divider)
            ReaderSheetListRow(
                icon = Icons.AutoMirrored.Outlined.MenuBook,
                label = stringResource(R.string.setting_arabic_script),
                value = when (activeScript) {
                    ArabicScript.INDOPAK -> stringResource(R.string.script_short_indopak)
                    ArabicScript.IMLAEI -> stringResource(R.string.script_short_imlaei)
                    ArabicScript.UTHMANI -> stringResource(R.string.script_short_uthmani)
                },
                onClick = { showScriptPicker = true },
                modifier = Modifier.testTag("sheet_row_arabic_script")
            )
            HorizontalDivider(color = colors.divider)
            ReaderSheetListRow(
                icon = Icons.Outlined.ChromeReaderMode,
                label = "Hifz Hide Mode (Text)",
                value = if (state.settings.hifzHideText) "On" else "Off",
                onClick = onToggleHifzMode,
                modifier = Modifier.testTag("sheet_row_hifz_mode")
            )
            HorizontalDivider(color = colors.divider)
            ReaderSheetListRow(
                icon = Icons.Outlined.Language,
                label = "Tajweed Color Cues",
                value = if (state.settings.showTajweedHints) "On" else "Off",
                onClick = onToggleTajweedHints,
                modifier = Modifier.testTag("sheet_row_tajweed_hints")
            )
            HorizontalDivider(color = colors.divider)
            ReaderSheetListRow(
                icon = Icons.Outlined.Speed,
                label = stringResource(R.string.setting_playback_speed),
                value = formatPlaybackSpeed(playbackSpeed),
                onClick = { showSpeedPopup = true },
                modifier = Modifier.testTag("sheet_row_playback_speed")
            )

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(QuranDimens.PrimaryButtonHeight)
                    .testTag("sheet_close_button"),
                shape = RoundedCornerShape(50),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.sheetBorder),
                shadowElevation = 0.dp,
                tonalElevation = 0.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.action_close),
                        style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                }
            }
        }
    }

    if (showScriptPicker) {
        ArabicScriptPickerDialog(
            selected = activeScript,
            onSelect = { script ->
                onSelectArabicScript(script)
                showScriptPicker = false
            },
            onDismiss = { showScriptPicker = false }
        )
    }

    if (showSpeedPopup) {
        PlaybackSpeedCompactPopup(
            selectedSpeed = playbackSpeed,
            onSelectSpeed = onSelectPlaybackSpeed,
            onDismiss = { showSpeedPopup = false },
            extendedColors = colors,
            testTagPrefix = "reader_speed_popup"
        )
    }
}

@Composable
private fun ReaderGridTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false
) {
    val colors = LocalQuranColors.current
    val containerColor = if (active) colors.primarySoft else colors.surface
    val borderColor = if (active) colors.primary else colors.sheetBorder

    Surface(
        onClick = onClick,
        modifier = modifier
            .height(76.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .background(containerColor)
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) colors.primary else colors.textPrimary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = QuranTypographyTokens.Caption,
                color = if (active) colors.primary else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ReaderSheetListRow(
    icon: ImageVector,
    label: String,
    value: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalQuranColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = QuranTypographyTokens.Body,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        if (value != null) {
            Text(
                text = value,
                style = QuranTypographyTokens.Label,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AyahActionBottomSheet(
    info: SelectedAyahInfo,
    displayArabicText: String? = null,
    isNightMode: Boolean = false,
    isAyahAudioDownloaded: Boolean = false,
    isDownloadingAyah: Boolean = false,
    isSurahAudioDownloaded: Boolean = false,
    hasTranslationAudio: Boolean = false,
    translationAudioSpeakerLabel: String? = null,
    verifiedUrduSpeakers: List<com.example.data.download.DownloadRepository.TranslationAudioSpeaker> = emptyList(),
    selectedSpeakerId: String? = null,
    isTranslationAudioPlaying: Boolean = false,
    isTranslationAudioLoading: Boolean = false,
    isSingleAyahPlaying: Boolean = false,
    onDismiss: () -> Unit,
    onListenSingleAyah: () -> Unit = {},
    onPlayFromHere: () -> Unit,
    onSelectTranslationSpeaker: (String) -> Unit = {},
    onToggleTranslationAudio: () -> Unit = {},
    onDownloadAyah: () -> Unit = {},
    onDownloadSurah: () -> Unit = {},
    onToggleBookmark: () -> Unit,
    onEditNote: () -> Unit,
    onOpenTafsir: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val baseColors = LocalQuranColors.current
    val activeScript = LocalArabicScript.current
    val colors = baseColors.forReaderOverlay(isNightMode)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    QuranOpaqueBottomSheet(
        onDismissRequest = onDismiss,
        extendedColors = colors,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 12.dp)
                .verticalScroll(rememberScrollState())
                .testTag("ayah_action_sheet")
        ) {
            QuranSheetDragHandle()
            Text(
                text = "${info.surahName} ${info.ayah.surahId}:${info.ayah.number}",
                style = QuranTypographyTokens.SectionTitle,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = displayArabicText ?: ArabicDiacriticsHelper.formatForScript(info.ayah.textUthmani, activeScript),
                style = QuranTypographyTokens.quranText(26, activeScript),
                color = colors.textPrimary,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth()
            )
            if (!info.translation.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = info.translation,
                    style = QuranTypographyTokens.translationText(15),
                    color = colors.textSecondary,
                    textAlign = if (isMostlyArabicText(info.translation)) TextAlign.End else TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = colors.divider)

            AyahActionRow(
                icon = if (isSingleAyahPlaying) Icons.Outlined.Stop else Icons.Outlined.VolumeUp,
                label = if (isSingleAyahPlaying) {
                    "Stop this ayah"
                } else if (isAyahAudioDownloaded) {
                    "Listen to this ayah (offline)"
                } else {
                    "Listen to this ayah (no full download)"
                },
                onClick = onListenSingleAyah,
                modifier = Modifier.testTag("ayah_action_listen_single")
            )
            HorizontalDivider(color = colors.divider)
            AyahActionRow(
                icon = Icons.Outlined.PlayArrow,
                label = stringResource(R.string.ayah_play_from),
                onClick = onPlayFromHere,
                modifier = Modifier.testTag("ayah_action_play")
            )
            if (!info.translation.isNullOrBlank()) {
                HorizontalDivider(color = colors.divider)
                AyahActionRow(
                    icon = when {
                        isTranslationAudioPlaying -> Icons.Outlined.Stop
                        else -> Icons.Outlined.VolumeUp
                    },
                    label = when {
                        isTranslationAudioLoading -> "Loading translation audio..."
                        isTranslationAudioPlaying -> "Stop translation audio"
                        hasTranslationAudio && !translationAudioSpeakerLabel.isNullOrBlank() ->
                            "Translation: $translationAudioSpeakerLabel"
                        else -> "Read translation aloud (device voice)"
                    },
                    onClick = onToggleTranslationAudio,
                    modifier = Modifier.testTag("ayah_action_translation_audio")
                )
                if (verifiedUrduSpeakers.size > 1) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(verifiedUrduSpeakers, key = { it.id }) { sp ->
                            val isSelected = sp.id == selectedSpeakerId
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectTranslationSpeaker(sp.id) },
                                label = {
                                    Text(
                                        text = sp.label,
                                        style = QuranTypographyTokens.Caption.copy(
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.primarySoft,
                                    selectedLabelColor = colors.primary
                                ),
                                modifier = Modifier.testTag("tr_speaker_${sp.id}")
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = colors.divider)
            AyahActionRow(
                icon = when {
                    isAyahAudioDownloaded -> Icons.Filled.CheckCircle
                    else -> Icons.Outlined.CloudDownload
                },
                label = when {
                    isDownloadingAyah -> "Downloading ayah audio..."
                    isAyahAudioDownloaded -> "Ayah audio downloaded"
                    else -> "Download this ayah audio"
                },
                onClick = onDownloadAyah,
                modifier = Modifier.testTag("ayah_action_download_ayah")
            )
            if (!isSurahAudioDownloaded) {
                HorizontalDivider(color = colors.divider)
                AyahActionRow(
                    icon = Icons.Outlined.Headphones,
                    label = "Download full surah (${info.surahName})",
                    onClick = onDownloadSurah,
                    modifier = Modifier.testTag("ayah_action_download_surah")
                )
            }
            HorizontalDivider(color = colors.divider)
            AyahActionRow(
                icon = Icons.AutoMirrored.Outlined.MenuBook,
                label = stringResource(R.string.sheet_tafsir),
                onClick = onOpenTafsir,
                modifier = Modifier.testTag("ayah_action_tafsir")
            )
            HorizontalDivider(color = colors.divider)
            AyahActionRow(
                icon = if (info.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                label = if (info.isBookmarked) stringResource(R.string.sheet_bookmarked) else stringResource(R.string.ayah_bookmark),
                onClick = onToggleBookmark,
                modifier = Modifier.testTag("ayah_action_bookmark")
            )
            HorizontalDivider(color = colors.divider)
            AyahActionRow(
                icon = Icons.Outlined.EditNote,
                label = stringResource(R.string.ayah_edit_note),
                onClick = onEditNote,
                modifier = Modifier.testTag("ayah_action_note")
            )
            HorizontalDivider(color = colors.divider)
            AyahActionRow(
                icon = Icons.Outlined.ContentCopy,
                label = stringResource(R.string.ayah_copy),
                onClick = onCopy,
                modifier = Modifier.testTag("ayah_action_copy")
            )
            HorizontalDivider(color = colors.divider)
            AyahActionRow(
                icon = Icons.Outlined.Share,
                label = stringResource(R.string.ayah_share),
                onClick = onShare,
                modifier = Modifier.testTag("ayah_action_share")
            )

            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag("ayah_sheet_close")
            ) {
                Text(
                    text = stringResource(R.string.action_close),
                    style = QuranTypographyTokens.Label,
                    color = colors.primary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TafsirBottomSheet(
    state: TafsirSheetState,
    isNightMode: Boolean = false,
    isTafsirAudioPlaying: Boolean = false,
    isTafsirAudioLoading: Boolean = false,
    onToggleTafsirAudio: () -> Unit = {},
    onSelectEdition: (String) -> Unit,
    onSelectAyah: (AyahEntity) -> Unit = {},
    onNavigateAyah: (Int) -> Unit,
    onDownloadOffline: () -> Unit,
    onCancelDownload: () -> Unit = {},
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val baseColors = LocalQuranColors.current
    val activeScript = LocalArabicScript.current
    val colors = baseColors.forReaderOverlay(isNightMode)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isArabicTafsir = state.selectedPack.language.equals("Arabic", ignoreCase = true) ||
        state.selectedPack.language.equals("Urdu", ignoreCase = true)
    val listState = rememberLazyListState()

    val bodyScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset = Offset(0f, available.y)

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity
            ): Velocity = Velocity(0f, available.y)
        }
    }

    LaunchedEffect(state.ayahGlobalIndex, state.selectedPack.id) {
        listState.scrollToItem(0)
    }

    val tafsirParagraphs = remember(state.tafsirBody) {
        state.tafsirBody
            .split(Regex("\\n{2,}"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    QuranOpaqueBottomSheet(
        onDismissRequest = onDismiss,
        extendedColors = colors,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .navigationBarsPadding()
                .testTag("tafsir_sheet")
        ) {
            QuranSheetDragHandle()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${state.surahName} ${state.surahId}:${state.ayahNumber}",
                        style = QuranTypographyTokens.SectionTitle,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "${state.selectedPack.name} • ${state.selectedPack.translator}",
                        style = QuranTypographyTokens.Caption,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.tafsirBody.isNotBlank() && !state.isLoading) {
                        androidx.compose.material3.IconButton(
                            onClick = onToggleTafsirAudio,
                            modifier = Modifier.testTag("tafsir_audio_toggle_btn")
                        ) {
                            when {
                                isTafsirAudioLoading -> CircularProgressIndicator(
                                    color = colors.primary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                isTafsirAudioPlaying -> Icon(
                                    imageVector = Icons.Outlined.Stop,
                                    contentDescription = "Stop tafsir audio",
                                    tint = ErrorRed
                                )
                                else -> Icon(
                                    imageVector = Icons.Outlined.VolumeUp,
                                    contentDescription = "Listen to tafsir",
                                    tint = colors.primary
                                )
                            }
                        }
                    }
                    TextButton(
                        onClick = { onNavigateAyah(-1) },
                        enabled = state.ayahGlobalIndex > 1
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = "Previous Ayah",
                            tint = if (state.ayahGlobalIndex > 1) colors.primary else colors.textTertiary
                        )
                    }
                    TextButton(
                        onClick = { onNavigateAyah(1) },
                        enabled = state.ayahGlobalIndex < 6236
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = "Next Ayah",
                            tint = if (state.ayahGlobalIndex < 6236) colors.primary else colors.textTertiary
                        )
                    }
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.availableTafsirs, key = { it.id }) { pack ->
                    val selected = pack.id == state.selectedPack.id
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectEdition(pack.id) },
                        label = {
                            Text(
                                text = pack.name,
                                style = QuranTypographyTokens.Caption.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = colors.surface,
                            labelColor = colors.textPrimary,
                            selectedContainerColor = colors.primarySoft,
                            selectedLabelColor = colors.primary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = colors.sheetBorder,
                            selectedBorderColor = colors.primary
                        ),
                        modifier = Modifier.testTag("tafsir_chip_${pack.id}")
                    )
                }
            }

            if (state.pageAyahs.size > 1) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(state.pageAyahs, key = { "pg_ayah_${it.globalIndex}" }) { pgAyah ->
                        val isCur = pgAyah.globalIndex == state.ayahGlobalIndex
                        FilterChip(
                            selected = isCur,
                            onClick = { onSelectAyah(pgAyah) },
                            label = {
                                Text(
                                    text = "${pgAyah.surahId}:${pgAyah.number}",
                                    style = QuranTypographyTokens.Caption.copy(
                                        fontWeight = if (isCur) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colors.paper,
                                labelColor = colors.textSecondary,
                                selectedContainerColor = colors.primary,
                                selectedLabelColor = androidx.compose.ui.graphics.Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isCur,
                                borderColor = colors.sheetBorder,
                                selectedBorderColor = colors.primary
                            ),
                            modifier = Modifier.testTag("tafsir_page_ayah_chip_${pgAyah.surahId}_${pgAyah.number}")
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.divider)

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .nestedScroll(bodyScrollConnection),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "ayah_preview_card") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.sheetBorder),
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.surface)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = state.arabicText,
                                style = QuranTypographyTokens.tafsirArabicText(24),
                                color = colors.textPrimary,
                                textAlign = TextAlign.End,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (!state.translationText.isNullOrBlank()) {
                                Text(
                                    text = state.translationText,
                                    style = QuranTypographyTokens.translationText(14),
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                }

                when {
                    state.isLoading -> {
                        item(key = "tafsir_loading") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    color = colors.primary,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.tafsir_loading),
                                    style = QuranTypographyTokens.Body,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                    !state.errorMessage.isNullOrBlank() -> {
                        item(key = "tafsir_error") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = state.errorMessage,
                                    style = QuranTypographyTokens.Body,
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                                QuranPrimaryButton(
                                    text = stringResource(R.string.action_retry),
                                    onClick = onRetry
                                )
                            }
                        }
                    }
                    tafsirParagraphs.isEmpty() -> {
                        item(key = "tafsir_single") {
                            val paraIsArabic = isArabicTafsir || isMostlyArabicText(state.tafsirBody)
                            if (paraIsArabic) {
                                Text(
                                    text = state.tafsirBody,
                                    style = QuranTypographyTokens.tafsirArabicText(20),
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Text(
                                    text = remember(state.tafsirBody) { formatTafsirMixedScript(state.tafsirBody) },
                                    style = QuranTypographyTokens.Body.copy(lineHeight = 25.sp),
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    else -> {
                        itemsIndexed(
                            items = tafsirParagraphs,
                            key = { idx, _ -> "para_${state.ayahGlobalIndex}_${state.selectedPack.id}_$idx" }
                        ) { _, paragraph ->
                            val paraIsArabic = isArabicTafsir || isMostlyArabicText(paragraph)
                            if (paraIsArabic) {
                                Text(
                                    text = paragraph,
                                    style = QuranTypographyTokens.tafsirArabicText(20),
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Text(
                                    text = remember(paragraph) { formatTafsirMixedScript(paragraph) },
                                    style = QuranTypographyTokens.Body.copy(lineHeight = 25.sp),
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                item(key = "tafsir_offline_card") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (state.isOfflinePackInstalled) colors.primarySoft else colors.paper,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (state.isOfflinePackInstalled) colors.primary else colors.sheetBorder
                        ),
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (state.isOfflinePackInstalled) colors.primarySoft else colors.paper)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            when {
                                state.isOfflinePackInstalled -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = colors.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "${state.selectedPack.name} is saved offline",
                                            style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.primary
                                        )
                                    }
                                }
                                state.isDownloadingPack -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Downloading ${state.selectedPack.name} (${state.downloadProgress}%)",
                                            style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.primary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = onCancelDownload) {
                                            Text(
                                                text = stringResource(R.string.action_cancel),
                                                style = QuranTypographyTokens.Label,
                                                color = colors.textSecondary
                                            )
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = { (state.downloadProgress.coerceIn(0, 100)) / 100f },
                                        color = colors.primary,
                                        trackColor = colors.surface,
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                }
                                else -> {
                                    val approxMb = (state.selectedPack.approxSizeKb / 1024.0).coerceAtLeast(0.5)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.tafsir_download_offline),
                                                style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                                                color = colors.textPrimary
                                            )
                                            Text(
                                                text = "${state.selectedPack.name} (~%.1f MB)".format(approxMb),
                                                style = QuranTypographyTokens.Caption,
                                                color = colors.textSecondary
                                            )
                                        }
                                        TextButton(
                                            onClick = onDownloadOffline,
                                            modifier = Modifier.testTag("tafsir_download_offline_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.CloudDownload,
                                                contentDescription = null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.download_action),
                                                style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                                                color = colors.primary
                                            )
                                        }
                                    }
                                    if (!state.downloadError.isNullOrBlank()) {
                                        Text(
                                            text = state.downloadError,
                                            style = QuranTypographyTokens.Caption,
                                            color = ErrorRed
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.divider)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(R.string.action_close),
                        style = QuranTypographyTokens.Label,
                        color = colors.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun AyahActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalQuranColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = QuranTypographyTokens.Body,
            color = colors.textPrimary
        )
    }
}

@Composable
fun GoToPageDialog(
    currentPage: Int,
    maxPage: Int = 604,
    displayOffset: Int = 0,
    isNightMode: Boolean = false,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val baseColors = LocalQuranColors.current
    val colors = baseColors.forReaderOverlay(isNightMode)
    val minDisplay = 1 + displayOffset
    val maxDisplay = maxPage + displayOffset
    var text by remember { mutableStateOf((currentPage + displayOffset).toString()) }
    var isError by remember { mutableStateOf(false) }

    fun submit() {
        val p = text.trim().toIntOrNull()
        if (p != null && p in minDisplay..maxDisplay) {
            onConfirm((p - displayOffset).coerceIn(1, maxPage))
        } else {
            isError = true
        }
    }

    QuranOpaqueDialog(
        onDismissRequest = onDismiss,
        extendedColors = colors,
        title = {
            Text(
                text = stringResource(R.string.sheet_go_to_page),
                style = QuranTypographyTokens.SectionTitle,
                color = colors.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val hintLabel = if (displayOffset > 0) {
                    "Page ($minDisplay–$maxDisplay)"
                } else {
                    stringResource(R.string.go_to_page_hint_range, maxPage)
                }
                val invalidLabel = if (displayOffset > 0) {
                    "Enter a page between $minDisplay and $maxDisplay"
                } else {
                    stringResource(R.string.go_to_page_invalid_range, maxPage)
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it.filter { ch -> ch.isDigit() }
                        isError = false
                    },
                    label = { Text(hintLabel, color = colors.textSecondary) },
                    singleLine = true,
                    isError = isError,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Go
                    ),
                    keyboardActions = KeyboardActions(onGo = { submit() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface,
                        errorContainerColor = colors.surface,
                        cursorColor = colors.primary,
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.sheetBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_go_to_page_input")
                )
                if (isError) {
                    Text(
                        text = invalidLabel,
                        style = QuranTypographyTokens.Caption,
                        color = ErrorRed,
                        modifier = Modifier.testTag("dialog_go_to_page_error")
                    )
                }
            }
        },
        confirmButton = {
            QuranPrimaryButton(
                text = stringResource(R.string.action_go),
                onClick = { submit() },
                modifier = Modifier.testTag("dialog_go_to_page_confirm")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JumpToSurahSheet(
    surahs: List<SurahEntity>,
    isArabicUi: Boolean,
    isNightMode: Boolean = false,
    onSelectSurah: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val baseColors = LocalQuranColors.current
    val colors = baseColors.forReaderOverlay(isNightMode)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset = Offset(0f, available.y)

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity
            ): Velocity = Velocity(0f, available.y)
        }
    }
    QuranOpaqueBottomSheet(
        onDismissRequest = onDismiss,
        extendedColors = colors,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .navigationBarsPadding()
        ) {
            QuranSheetDragHandle()
            Text(
                text = stringResource(R.string.sheet_jump_to_surah),
                style = QuranTypographyTokens.SectionTitle,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
            HorizontalDivider(color = colors.divider)
            LazyColumn(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .nestedScroll(listScrollConnection)
            ) {
                items(surahs, key = { it.id }) { surah ->
                    SurahRow(
                        surah = surah,
                        isArabicUi = isArabicUi,
                        onClick = { onSelectSurah(surah.id) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = colors.divider
                    )
                }
            }
        }
    }
}

@Composable
fun NoteEditorDialog(
    info: SelectedAyahInfo,
    isNightMode: Boolean = false,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val baseColors = LocalQuranColors.current
    val colors = baseColors.forReaderOverlay(isNightMode)
    var noteText by remember(info.ayah.globalIndex) { mutableStateOf(info.existingNote ?: "") }

    QuranOpaqueDialog(
        onDismissRequest = onDismiss,
        extendedColors = colors,
        title = {
            Text(
                text = "${info.surahName} ${info.ayah.surahId}:${info.ayah.number}",
                style = QuranTypographyTokens.SectionTitle,
                color = colors.textPrimary
            )
        },
        text = {
            val activeScript = LocalArabicScript.current
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = ArabicDiacriticsHelper.formatForScript(info.ayah.textUthmani, activeScript),
                    style = QuranTypographyTokens.quranText(22, activeScript),
                    color = colors.textPrimary,
                    textAlign = TextAlign.End,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    placeholder = { Text(stringResource(R.string.note_hint), color = colors.textTertiary) },
                    minLines = 3,
                    maxLines = 6,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface,
                        errorContainerColor = colors.surface,
                        cursorColor = colors.primary,
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.sheetBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_editor_input")
                )
            }
        },
        confirmButton = {
            QuranPrimaryButton(
                text = stringResource(R.string.action_save),
                onClick = { onSave(noteText) },
                modifier = Modifier.testTag("note_editor_save")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
            }
        }
    )
}

private val TAFSIR_ARABIC_RUN_REGEX =
    Regex("[\\u0600-\\u06FF\\u0750-\\u077F\\u08A0-\\u08FF\\uFB50-\\uFDFF\\uFE70-\\uFEFF][\\u0600-\\u06FF\\u0750-\\u077F\\u08A0-\\u08FF\\uFB50-\\uFDFF\\uFE70-\\uFEFF\\s\\u060C\\u061B\\u061F\\u0640\\u06DD\\u06DE\\u06E9()\\[\\]«»\"'،؛؟]*")

private fun isArabicScriptChar(ch: Char): Boolean =
    ch in '\u0600'..'\u06FF' ||
        ch in '\u0750'..'\u077F' ||
        ch in '\u08A0'..'\u08FF' ||
        ch in '\uFB50'..'\uFDFF' ||
        ch in '\uFE70'..'\uFEFF'

private fun isMostlyArabicText(text: String): Boolean {
    var arabicCount = 0
    var latinCount = 0
    for (ch in text) {
        if (isArabicScriptChar(ch) && ch.isLetter()) {
            arabicCount++
        } else if (ch in 'a'..'z' || ch in 'A'..'Z') {
            latinCount++
        }
    }
    return arabicCount > 0 && arabicCount >= latinCount
}

private fun formatTafsirMixedScript(text: String): AnnotatedString = buildAnnotatedString {
    append(text)
    for (match in TAFSIR_ARABIC_RUN_REGEX.findAll(text)) {
        if (match.value.any { isArabicScriptChar(it) && it.isLetter() }) {
            addStyle(
                style = SpanStyle(fontFamily = AmiriFamily, fontSize = 19.sp),
                start = match.range.first,
                end = match.range.last + 1
            )
        }
    }
}

/**
 * Non-blocking real-time translation overlay synced with the currently open Mushaf page.
 * Allows switching between installed translation languages directly or opening full Settings
 * to choose and download any language.
 */
@Composable
fun LivePageTranslationPanel(
    currentPage: Int,
    surahName: String,
    selectedTranslationId: String,
    availableTranslations: List<TranslationPack>,
    translations: List<AyahWithTranslation>,
    isLoading: Boolean,
    isNightMode: Boolean,
    isLandscapeSidePane: Boolean,
    activeAudioAyahGlobal: Int? = null,
    isAudioLoading: Boolean = false,
    onToggleAyahTranslationAudio: (AyahWithTranslation) -> Unit = {},
    onSelectTranslation: (String) -> Unit,
    onOpenAllLanguages: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val baseColors = LocalQuranColors.current
    val colors = baseColors.forReaderOverlay(isNightMode)
    val activeScript = LocalArabicScript.current
    val listState = rememberLazyListState()

    LaunchedEffect(currentPage, selectedTranslationId) {
        listState.scrollToItem(0)
    }

    val panelShape = if (isLandscapeSidePane) {
        RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)
    } else {
        RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    }

    Surface(
        shape = panelShape,
        color = colors.sheetSurface,
        border = BorderStroke(1.dp, colors.sheetBorder),
        shadowElevation = 10.dp,
        tonalElevation = 0.dp,
        modifier = modifier.testTag("live_translation_panel")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.live_translation_title),
                        style = QuranTypographyTokens.SectionTitle.copy(fontSize = 15.5.sp),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val dispPage = com.example.data.quran.IndoPakPageCatalog.displayPageNumber(currentPage, activeScript)
                    Text(
                        text = if (surahName.isNotBlank()) {
                            "$surahName • ${stringResource(R.string.translation_page_label, dispPage)}"
                        } else {
                            stringResource(R.string.translation_page_label, dispPage)
                        },
                        style = QuranTypographyTokens.Caption,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = onOpenAllLanguages,
                    modifier = Modifier.testTag("live_translation_all_languages_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Language,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.change_language),
                        style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primary,
                        maxLines = 1
                    )
                }
                androidx.compose.material3.IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("live_translation_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = colors.textSecondary
                    )
                }
            }

            // Quick installed language chips
            if (availableTranslations.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(availableTranslations, key = { it.id }) { pack ->
                        val effectiveSelected = if (selectedTranslationId == "none") "en.sahih" else selectedTranslationId
                        val selected = pack.id == effectiveSelected
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectTranslation(pack.id) },
                            label = {
                                Text(
                                    text = "${pack.language} • ${pack.name}",
                                    style = QuranTypographyTokens.Caption.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colors.surface,
                                labelColor = colors.textPrimary,
                                selectedContainerColor = colors.primarySoft,
                                selectedLabelColor = colors.primary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = colors.sheetBorder,
                                selectedBorderColor = colors.primary
                            ),
                            modifier = Modifier.testTag("live_translation_chip_${pack.id}")
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.divider)

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = colors.primary)
                    }
                }
                translations.isEmpty() || translations.all { it.translationText.isNullOrBlank() } -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
                    ) {
                        Text(
                            text = stringResource(R.string.translation_empty_hint),
                            style = QuranTypographyTokens.Body,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        QuranPrimaryButton(
                            text = stringResource(R.string.change_language),
                            onClick = onOpenAllLanguages
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(translations, key = { "live_tr_${it.globalIndex}" }) { item ->
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "${item.surahId}:${item.number}",
                                            style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.Bold),
                                            color = colors.primary
                                        )
                                        val isThisPlaying = activeAudioAyahGlobal == item.globalIndex
                                        androidx.compose.material3.IconButton(
                                            onClick = { onToggleAyahTranslationAudio(item) },
                                            modifier = Modifier.testTag("live_tr_audio_${item.surahId}_${item.number}")
                                        ) {
                                            when {
                                                isThisPlaying && isAudioLoading -> CircularProgressIndicator(
                                                    strokeWidth = 2.dp,
                                                    color = colors.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                isThisPlaying -> Icon(
                                                    imageVector = Icons.Outlined.Stop,
                                                    contentDescription = "Stop translation audio",
                                                    tint = ErrorRed,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                else -> Icon(
                                                    imageVector = Icons.Outlined.VolumeUp,
                                                    contentDescription = "Play translation audio",
                                                    tint = colors.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = item.textUthmani,
                                        style = QuranTypographyTokens.quranText(16, activeScript),
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(start = 10.dp)
                                    )
                                }
                                if (!item.translationText.isNullOrBlank()) {
                                    Text(
                                        text = item.translationText,
                                        style = QuranTypographyTokens.Body.copy(
                                            fontSize = 14.5.sp,
                                            lineHeight = 22.sp
                                        ),
                                        color = colors.textPrimary,
                                        textAlign = if (isMostlyArabicText(item.translationText)) TextAlign.End else TextAlign.Start,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                HorizontalDivider(
                                    color = colors.divider.copy(alpha = 0.65f),
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


