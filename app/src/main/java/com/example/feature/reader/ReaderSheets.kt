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
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChromeReaderMode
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.quran.SurahEntity
import com.example.domain.model.formatNumber
import com.example.domain.usecase.ArabicDiacriticsHelper
import com.example.ui.components.QuranOpaqueDialog
import com.example.ui.components.QuranPrimaryButton
import com.example.ui.components.QuranSheetDragHandle
import com.example.ui.components.SurahRow
import com.example.ui.theme.DarkExtendedColors
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LightExtendedColors
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import com.example.ui.theme.ScrimColor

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
    onTogglePageView: () -> Unit
) {
    val baseColors = LocalQuranColors.current
    val colors = if (baseColors.isDark || isNightMode) DarkExtendedColors else LightExtendedColors
    val context = LocalContext.current
    val isArabic = state.settings.language == "ar"
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val assetName = "file:///android_asset/pages/page${state.currentPage.toString().padStart(3, '0')}.png"
    val surahName = state.currentSurah?.let {
        if (isArabic) it.nameArabic else it.nameTransliteration
    } ?: ""

    val sheetShape = RoundedCornerShape(topStart = QuranDimens.SheetTopRadius, topEnd = QuranDimens.SheetTopRadius)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = sheetShape,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
        tonalElevation = 0.dp,
        scrimColor = ScrimColor,
        dragHandle = null
    ) {
        CompositionLocalProvider(LocalQuranColors provides colors) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = sheetShape,
                color = colors.surface,
                contentColor = colors.textPrimary,
                border = BorderStroke(1.dp, colors.divider),
                tonalElevation = 0.dp,
                shadowElevation = 16.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface, sheetShape)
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
                        .background(colors.paper)
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(assetName).size(120, 200).build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = surahName,
                        style = QuranTypographyTokens.SectionTitle,
                        color = colors.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.page_juz_short, state.currentPage, state.currentJuz),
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
                value = formatNumber(state.currentPage, isArabic),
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

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(QuranDimens.PrimaryButtonHeight)
                    .testTag("sheet_close_button"),
                shape = RoundedCornerShape(50),
                color = colors.chip,
                border = BorderStroke(1.dp, colors.divider),
                shadowElevation = 0.dp,
                tonalElevation = 0.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.action_close),
                        style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                }
            }
        }
            }
        }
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
    val containerColor = if (active) colors.primarySoft else colors.paper
    val borderColor = if (active) colors.primary else colors.divider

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
    isNightMode: Boolean = false,
    onDismiss: () -> Unit,
    onPlayFromHere: () -> Unit,
    onToggleBookmark: () -> Unit,
    onEditNote: () -> Unit,
    onOpenTafsir: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val baseColors = LocalQuranColors.current
    val colors = if (baseColors.isDark || isNightMode) DarkExtendedColors else LightExtendedColors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetShape = RoundedCornerShape(topStart = QuranDimens.SheetTopRadius, topEnd = QuranDimens.SheetTopRadius)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = sheetShape,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
        tonalElevation = 0.dp,
        scrimColor = ScrimColor,
        dragHandle = null
    ) {
        CompositionLocalProvider(LocalQuranColors provides colors) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = sheetShape,
                color = colors.surface,
                contentColor = colors.textPrimary,
                border = BorderStroke(1.dp, colors.divider),
                tonalElevation = 0.dp,
                shadowElevation = 16.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface, sheetShape)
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
                text = ArabicDiacriticsHelper.formatSilkDisplay(info.ayah.textUthmani),
                style = QuranTypographyTokens.quranText(26),
                color = colors.textPrimary,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth()
            )
            if (!info.translation.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = info.translation,
                    style = QuranTypographyTokens.translationText(15),
                    color = colors.textSecondary
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = colors.divider)

            AyahActionRow(
                icon = Icons.Outlined.PlayArrow,
                label = stringResource(R.string.ayah_play_from),
                onClick = onPlayFromHere,
                modifier = Modifier.testTag("ayah_action_play")
            )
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
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TafsirBottomSheet(
    state: TafsirSheetState,
    isNightMode: Boolean = false,
    onSelectEdition: (String) -> Unit,
    onNavigateAyah: (Int) -> Unit,
    onDownloadOffline: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val baseColors = LocalQuranColors.current
    val colors = if (baseColors.isDark || isNightMode) DarkExtendedColors else LightExtendedColors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isArabicTafsir = state.selectedPack.language.equals("Arabic", ignoreCase = true)

    val sheetShape = RoundedCornerShape(topStart = QuranDimens.SheetTopRadius, topEnd = QuranDimens.SheetTopRadius)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = sheetShape,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
        tonalElevation = 0.dp,
        scrimColor = ScrimColor,
        dragHandle = null
    ) {
        CompositionLocalProvider(LocalQuranColors provides colors) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = sheetShape,
                color = colors.surface,
                contentColor = colors.textPrimary,
                border = BorderStroke(1.dp, colors.divider),
                tonalElevation = 0.dp,
                shadowElevation = 16.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface, sheetShape)
                        .heightIn(max = 620.dp)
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
                            containerColor = colors.chip,
                            labelColor = colors.textPrimary,
                            selectedContainerColor = colors.primarySoft,
                            selectedLabelColor = colors.primary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = colors.divider,
                            selectedBorderColor = colors.primary
                        ),
                        modifier = Modifier.testTag("tafsir_chip_${pack.id}")
                    )
                }
            }

            HorizontalDivider(color = colors.divider)

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.paper,
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = ArabicDiacriticsHelper.formatSilkDisplay(state.arabicText),
                            style = QuranTypographyTokens.quranText(24),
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

                when {
                    state.isLoading -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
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
                    !state.errorMessage.isNullOrBlank() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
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
                    else -> {
                        Text(
                            text = if (isArabicTafsir) ArabicDiacriticsHelper.formatSilkDisplay(state.tafsirBody) else state.tafsirBody,
                            style = if (isArabicTafsir) QuranTypographyTokens.quranText(20) else QuranTypographyTokens.Body,
                            color = colors.textPrimary,
                            textAlign = if (isArabicTafsir) TextAlign.End else TextAlign.Start,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (!state.isOfflinePackInstalled && !state.isDownloadingPack) {
                    TextButton(
                        onClick = onDownloadOffline,
                        modifier = Modifier.align(Alignment.Start)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudDownload,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.tafsir_download_offline),
                            style = QuranTypographyTokens.Label,
                            color = colors.primary
                        )
                    }
                } else if (state.isDownloadingPack) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            color = colors.primary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.downloading_active_title),
                            style = QuranTypographyTokens.Caption,
                            color = colors.primary
                        )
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
    isNightMode: Boolean = false,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val baseColors = LocalQuranColors.current
    val colors = if (baseColors.isDark || isNightMode) DarkExtendedColors else LightExtendedColors
    var text by remember { mutableStateOf(currentPage.toString()) }
    var isError by remember { mutableStateOf(false) }

    fun submit() {
        val p = text.trim().toIntOrNull()
        if (p != null && p in 1..604) {
            onConfirm(p)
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
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it.filter { ch -> ch.isDigit() }
                        isError = false
                    },
                    label = { Text(stringResource(R.string.go_to_page_hint), color = colors.textSecondary) },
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
                        focusedContainerColor = colors.paper,
                        unfocusedContainerColor = colors.paper,
                        cursorColor = colors.primary,
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.divider
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_go_to_page_input")
                )
                if (isError) {
                    Text(
                        text = stringResource(R.string.go_to_page_invalid),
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
    val colors = if (baseColors.isDark || isNightMode) DarkExtendedColors else LightExtendedColors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetShape = RoundedCornerShape(topStart = QuranDimens.SheetTopRadius, topEnd = QuranDimens.SheetTopRadius)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = sheetShape,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
        tonalElevation = 0.dp,
        scrimColor = ScrimColor,
        dragHandle = null
    ) {
        CompositionLocalProvider(LocalQuranColors provides colors) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = sheetShape,
                color = colors.surface,
                contentColor = colors.textPrimary,
                border = BorderStroke(1.dp, colors.divider),
                tonalElevation = 0.dp,
                shadowElevation = 16.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface, sheetShape)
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
                    LazyColumn {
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
    val colors = if (baseColors.isDark || isNightMode) DarkExtendedColors else LightExtendedColors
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
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = ArabicDiacriticsHelper.formatSilkDisplay(info.ayah.textUthmani),
                    style = QuranTypographyTokens.quranText(22),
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
                        focusedContainerColor = colors.paper,
                        unfocusedContainerColor = colors.paper,
                        cursorColor = colors.primary,
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.divider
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
