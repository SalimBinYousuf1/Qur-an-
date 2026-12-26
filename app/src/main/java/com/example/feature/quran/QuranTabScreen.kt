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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppContainer
import com.example.R
import com.example.data.prefs.ArabicScript
import com.example.data.prefs.UserSettings
import com.example.data.quran.IndoPakPageCatalog
import com.example.domain.model.formatNumber
import com.example.domain.usecase.ArabicDiacriticsHelper
import com.example.ui.components.CardSection
import com.example.ui.components.CircleIconButton
import com.example.ui.components.LocalBottomChromePadding
import com.example.ui.components.QuranCard
import com.example.ui.components.QuranPrimaryButton
import com.example.ui.components.SegmentedControl
import com.example.ui.components.SurahRow
import com.example.ui.components.appBackdropBrush
import com.example.ui.components.neumorphicInset
import com.example.ui.components.neumorphicRecessedColor
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalArabicScript
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens

@Composable
fun QuranTabScreen(
    container: AppContainer,
    onOpenSearch: () -> Unit,
    onOpenReader: (surahId: Int, ayah: Int, page: Int) -> Unit,
    onOpenPage: (page: Int) -> Unit,
    onScrollStateChanged: (Boolean) -> Unit = {},
    scrollToTopSignal: Int = 0
) {
    val colors = LocalQuranColors.current
    val surahs by container.quranRepository.observeAllSurahs().collectAsStateWithLifecycle(initialValue = emptyList())
    val juzs by container.quranRepository.observeAllJuzs().collectAsStateWithLifecycle(initialValue = emptyList())
    val settings by container.preferences.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
    val isArabic = settings.language == "ar"
    val activeScript = LocalArabicScript.current
    val maxPage = IndoPakPageCatalog.totalPagesFor(activeScript)
    val bottomChromePad = LocalBottomChromePadding.current

    var selectedSegment by remember { mutableIntStateOf(0) }
    var pageInput by remember { mutableStateOf("") }
    var pageError by remember { mutableStateOf(false) }

    val surahListState = rememberLazyListState()
    val juzListState = rememberLazyListState()

    val isScrolledDown by remember(selectedSegment, surahListState, juzListState) {
        derivedStateOf {
            when (selectedSegment) {
                0 -> surahListState.firstVisibleItemIndex > 0 || surahListState.firstVisibleItemScrollOffset > 24
                1 -> juzListState.firstVisibleItemIndex > 0 || juzListState.firstVisibleItemScrollOffset > 24
                else -> false
            }
        }
    }

    LaunchedEffect(isScrolledDown) {
        onScrollStateChanged(isScrolledDown)
    }

    DisposableEffect(Unit) {
        onDispose { onScrollStateChanged(false) }
    }

    var lastScrollSignal by remember { mutableIntStateOf(scrollToTopSignal) }
    LaunchedEffect(scrollToTopSignal) {
        if (scrollToTopSignal > lastScrollSignal) {
            lastScrollSignal = scrollToTopSignal
            when (selectedSegment) {
                0 -> surahListState.animateScrollToItem(0)
                1 -> juzListState.animateScrollToItem(0)
            }
        } else {
            lastScrollSignal = scrollToTopSignal
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackdropBrush())
            .statusBarsPadding()
            .testTag("quran_tab_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 840.dp)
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
            modifier = Modifier
                .widthIn(max = 840.dp)
                .padding(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 8.dp)
        )

        when (selectedSegment) {
            0 -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 840.dp)
                        .navigationBarsPadding()
                        .padding(
                            start = QuranDimens.ScreenHorizontalPadding + 4.dp,
                            end = QuranDimens.ScreenHorizontalPadding + 4.dp,
                            top = 10.dp,
                            bottom = 12.dp + bottomChromePad
                        )
                ) {
                    QuranCard(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("quran_surah_container"),
                        shape = RoundedCornerShape(24.dp),
                        shadowElevation = 4.dp
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            LazyColumn(
                                state = surahListState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("quran_surah_inner_list"),
                                contentPadding = PaddingValues(vertical = 6.dp)
                            ) {
                                itemsIndexed(surahs, key = { _, s -> s.id }) { idx, surah ->
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        SurahRow(
                                            surah = surah,
                                            isArabicUi = isArabic,
                                            onClick = { onOpenReader(surah.id, 1, surah.startPage) },
                                            startPadding = 14.dp,
                                            endPadding = 64.dp
                                        )
                                        if (idx < surahs.lastIndex) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(start = 66.dp, end = 64.dp),
                                                color = colors.divider
                                            )
                                        }
                                    }
                                }
                            }
                            val dialSurahNames = remember(surahs, isArabic, activeScript) {
                                surahs.map { s ->
                                    if (isArabic) {
                                        ArabicDiacriticsHelper.formatForScript(s.nameArabic, activeScript)
                                    } else {
                                        s.nameTransliteration
                                    }
                                }
                            }
                            SurahClockDialSidebar(
                                listState = surahListState,
                                totalCount = surahs.size,
                                isArabicUi = isArabic,
                                surahNames = dialSurahNames,
                                modifier = Modifier.align(Alignment.CenterEnd)
                            )
                        }
                    }
                }
            }

            1 -> {
                val surahMap = remember(surahs) { surahs.associateBy { it.id } }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 840.dp)
                        .navigationBarsPadding()
                        .padding(
                            start = QuranDimens.ScreenHorizontalPadding + 4.dp,
                            end = QuranDimens.ScreenHorizontalPadding + 4.dp,
                            top = 10.dp,
                            bottom = 12.dp + bottomChromePad
                        )
                ) {
                    QuranCard(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("quran_juz_container"),
                        shape = RoundedCornerShape(24.dp),
                        shadowElevation = 4.dp
                    ) {
                        LazyColumn(
                            state = juzListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("quran_juz_inner_list"),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            itemsIndexed(juzs, key = { _, j -> j.id }) { idx, juz ->
                                val surahName = surahMap[juz.startSurahId]?.let {
                                    if (isArabic) ArabicDiacriticsHelper.formatForScript(it.nameArabic, activeScript) else it.nameTransliteration
                                } ?: ""

                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (activeScript == ArabicScript.INDOPAK) {
                                                    onOpenReader(-1, 1, IndoPakPageCatalog.juzStartPage(juz.id))
                                                } else {
                                                    onOpenReader(juz.startSurahId, juz.startAyahNumber, juz.startPage)
                                                }
                                            }
                                            .padding(horizontal = 16.dp, vertical = 13.dp)
                                            .testTag("juz_row_${juz.id}"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(if (colors.isNeumorphic) neumorphicRecessedColor(colors) else colors.primarySoft)
                                                .then(
                                                    if (colors.isNeumorphic) {
                                                        Modifier.neumorphicInset(
                                                            cornerRadius = 20.dp,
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
                                            Text(
                                                text = formatNumber(juz.id, isArabic),
                                                style = QuranTypographyTokens.Label.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
                                                color = colors.primary
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${stringResource(R.string.seg_juz)} ${formatNumber(juz.id, isArabic)}",
                                                style = QuranTypographyTokens.Body,
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val displayJuzPage = if (activeScript == ArabicScript.INDOPAK) {
                                                IndoPakPageCatalog.displayPageNumber(
                                                    IndoPakPageCatalog.juzStartPage(juz.id),
                                                    activeScript
                                                )
                                            } else {
                                                juz.startPage
                                            }
                                            Text(
                                                text = "$surahName ${formatNumber(juz.startAyahNumber, isArabic)} • ${stringResource(R.string.seg_page)} ${formatNumber(displayJuzPage, isArabic)}",
                                                style = QuranTypographyTokens.Caption,
                                                color = colors.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = ArabicDiacriticsHelper.formatForScript(juz.firstAyahTextArabic, activeScript),
                                            style = QuranTypographyTokens.arabicListName(activeScript),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 120.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(if (colors.isNeumorphic) neumorphicRecessedColor(colors) else colors.chip)
                                                .then(
                                                    if (colors.isNeumorphic) {
                                                        Modifier.neumorphicInset(
                                                            cornerRadius = 15.dp,
                                                            isDark = colors.isDark,
                                                            offset = 2.5.dp,
                                                            blurRadius = 4.dp
                                                        )
                                                    } else {
                                                        Modifier
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                                contentDescription = null,
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    if (idx < juzs.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 68.dp, end = 16.dp),
                                            color = colors.divider
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                fun submitPage() {
                    val p = pageInput.trim().toIntOrNull()
                    if (p != null && p in 1..maxPage) {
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
                                text = stringResource(R.string.go_to_page_hint_range, maxPage),
                                style = QuranTypographyTokens.SectionTitle,
                                color = colors.textPrimary
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (colors.isNeumorphic) neumorphicRecessedColor(colors) else colors.chip)
                                    .then(
                                        if (colors.isNeumorphic) {
                                            Modifier.neumorphicInset(
                                                cornerRadius = 16.dp,
                                                isDark = colors.isDark,
                                                offset = 3.5.dp,
                                                blurRadius = 6.dp
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                OutlinedTextField(
                                    value = pageInput,
                                    onValueChange = {
                                        pageInput = it.filter { ch -> ch.isDigit() }
                                        pageError = false
                                    },
                                    placeholder = { Text("1 - $maxPage", color = colors.textTertiary) },
                                    singleLine = true,
                                    isError = pageError,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Go
                                    ),
                                    keyboardActions = KeyboardActions(onGo = { submitPage() }),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = colors.primary,
                                        unfocusedBorderColor = Color.Transparent,
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent,
                                        focusedTextColor = colors.textPrimary,
                                        unfocusedTextColor = colors.textPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("go_to_page_input")
                                )
                            }
                            if (pageError) {
                                Text(
                                    text = stringResource(R.string.go_to_page_invalid_range, maxPage),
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
