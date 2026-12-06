package com.example.feature.quran

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppContainer
import com.example.R
import com.example.data.prefs.UserSettings
import com.example.domain.model.formatNumber
import com.example.ui.components.CardSection
import com.example.ui.components.CircleIconButton
import com.example.ui.components.QuranPrimaryButton
import com.example.ui.components.SegmentedControl
import com.example.ui.components.SurahRow
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens

@Composable
fun QuranTabScreen(
    container: AppContainer,
    onOpenSearch: () -> Unit,
    onOpenReader: (surahId: Int, ayah: Int, page: Int) -> Unit,
    onOpenPage: (page: Int) -> Unit
) {
    val colors = LocalQuranColors.current
    val surahs by container.quranRepository.observeAllSurahs().collectAsStateWithLifecycle(initialValue = emptyList())
    val juzs by container.quranRepository.observeAllJuzs().collectAsStateWithLifecycle(initialValue = emptyList())
    val settings by container.preferences.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
    val isArabic = settings.language == "ar"

    var selectedSegment by remember { mutableIntStateOf(0) }
    var pageInput by remember { mutableStateOf("") }
    var pageError by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .testTag("quran_tab_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(QuranDimens.TopBarHeight)
                .padding(horizontal = QuranDimens.ScreenHorizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.tab_quran),
                style = QuranTypographyTokens.ScreenTitle,
                color = colors.textPrimary
            )
            CircleIconButton(
                icon = Icons.Outlined.Search,
                contentDescription = stringResource(R.string.reader_search),
                onClick = onOpenSearch,
                modifier = Modifier.testTag("quran_search_button")
            )
        }

        SegmentedControl(
            options = listOf(
                stringResource(R.string.seg_surah),
                stringResource(R.string.seg_juz),
                stringResource(R.string.seg_page)
            ),
            selectedIndex = selectedSegment,
            onSelect = { selectedSegment = it },
            modifier = Modifier.padding(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 8.dp)
        )

        when (selectedSegment) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        horizontal = QuranDimens.ScreenHorizontalPadding,
                        vertical = 10.dp
                    )
                ) {
                    itemsIndexed(surahs, key = { _, s -> s.id }) { index, surah ->
                        val isFirst = index == 0
                        val isLast = index == surahs.lastIndex
                        val shape = when {
                            isFirst && isLast -> RoundedCornerShape(QuranDimens.CardRadius)
                            isFirst -> RoundedCornerShape(topStart = QuranDimens.CardRadius, topEnd = QuranDimens.CardRadius)
                            isLast -> RoundedCornerShape(bottomStart = QuranDimens.CardRadius, bottomEnd = QuranDimens.CardRadius)
                            else -> RoundedCornerShape(0.dp)
                        }
                        Surface(
                            shape = shape,
                            color = colors.surface,
                            border = BorderStroke(0.5.dp, colors.divider)
                        ) {
                            Column {
                                SurahRow(
                                    surah = surah,
                                    isArabicUi = isArabic,
                                    onClick = { onOpenReader(surah.id, 1, surah.startPage) }
                                )
                                if (!isLast) {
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

            1 -> {
                val surahMap = remember(surahs) { surahs.associateBy { it.id } }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        horizontal = QuranDimens.ScreenHorizontalPadding,
                        vertical = 10.dp
                    )
                ) {
                    itemsIndexed(juzs, key = { _, j -> j.id }) { index, juz ->
                        val isFirst = index == 0
                        val isLast = index == juzs.lastIndex
                        val shape = when {
                            isFirst && isLast -> RoundedCornerShape(QuranDimens.CardRadius)
                            isFirst -> RoundedCornerShape(topStart = QuranDimens.CardRadius, topEnd = QuranDimens.CardRadius)
                            isLast -> RoundedCornerShape(bottomStart = QuranDimens.CardRadius, bottomEnd = QuranDimens.CardRadius)
                            else -> RoundedCornerShape(0.dp)
                        }
                        val surahName = surahMap[juz.startSurahId]?.let {
                            if (isArabic) it.nameArabic else it.nameTransliteration
                        } ?: ""

                        Surface(
                            shape = shape,
                            color = colors.surface,
                            border = BorderStroke(0.5.dp, colors.divider)
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onOpenReader(juz.startSurahId, juz.startAyahNumber, juz.startPage)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                        .testTag("juz_row_${juz.id}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(colors.primarySoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = formatNumber(juz.id, isArabic),
                                            style = QuranTypographyTokens.Label,
                                            color = colors.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${stringResource(R.string.seg_juz)} ${formatNumber(juz.id, isArabic)}",
                                            style = QuranTypographyTokens.Body,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = "$surahName ${formatNumber(juz.startAyahNumber, isArabic)} • ${stringResource(R.string.seg_page)} ${formatNumber(juz.startPage, isArabic)}",
                                            style = QuranTypographyTokens.Caption,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = juz.firstAyahTextArabic,
                                        style = QuranTypographyTokens.ArabicListName,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 140.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                if (!isLast) {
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

            else -> {
                fun submitPage() {
                    val p = pageInput.trim().toIntOrNull()
                    if (p != null && p in 1..604) {
                        pageError = false
                        onOpenPage(p)
                    } else {
                        pageError = true
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CardSection(modifier = Modifier.widthIn(max = 520.dp)) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.go_to_page_hint),
                                style = QuranTypographyTokens.SectionTitle,
                                color = colors.textPrimary
                            )
                            OutlinedTextField(
                                value = pageInput,
                                onValueChange = {
                                    pageInput = it.filter { ch -> ch.isDigit() }
                                    pageError = false
                                },
                                placeholder = { Text("1 - 604", color = colors.textTertiary) },
                                singleLine = true,
                                isError = pageError,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Go
                                ),
                                keyboardActions = KeyboardActions(onGo = { submitPage() }),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colors.primary,
                                    unfocusedBorderColor = colors.divider
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("go_to_page_input")
                            )
                            if (pageError) {
                                Text(
                                    text = stringResource(R.string.go_to_page_invalid),
                                    style = QuranTypographyTokens.Caption,
                                    color = ErrorRed,
                                    modifier = Modifier.testTag("go_to_page_error")
                                )
                            }
                            QuranPrimaryButton(
                                text = stringResource(R.string.action_go),
                                onClick = { submitPage() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("go_to_page_button")
                            )
                        }
                    }
                }
            }
        }
    }
}
