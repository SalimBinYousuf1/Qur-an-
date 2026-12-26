package com.example.feature.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import com.example.data.hadith.HadithBook
import com.example.data.hadith.HadithEntry
import com.example.data.quran.IndoPakPageCatalog
import com.example.data.quran.SearchHit
import com.example.data.quran.SurahEntity
import com.example.domain.usecase.ArabicDiacriticsHelper
import com.example.domain.usecase.QuranSearchEngine
import com.example.domain.usecase.SearchSuggestion
import com.example.domain.usecase.SuggestionKind
import com.example.ui.components.CircleIconButton
import com.example.ui.components.QuranCard
import com.example.ui.components.appBackdropBrush
import com.example.ui.components.neumorphicInset
import com.example.ui.components.neumorphicRecessedColor
import com.example.ui.theme.LocalArabicScript
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class SearchTarget { ARABIC, TRANSLATION, TAFSIR, HADITH }

data class SearchUiState(
    val query: String = "",
    val target: SearchTarget = SearchTarget.ARABIC,
    val results: List<SearchHit> = emptyList(),
    val hadithResults: List<HadithEntry> = emptyList(),
    val hadithBooks: Map<String, HadithBook> = emptyMap(),
    val suggestions: List<SearchSuggestion> = emptyList(),
    val exactMatch: SearchSuggestion? = null,
    val exactMatchSurah: SurahEntity? = null,
    val didYouMean: SurahEntity? = null,
    val usedSmartMatch: Boolean = false,
    val hasSearched: Boolean = false,
    val canLoadMore: Boolean = false,
    val isLoading: Boolean = false,
    val hasDownloadedTafsirs: Boolean = true
)

class SearchViewModel(
    private val container: AppContainer,
    private val filterSurahId: Int?,
    initialQuery: String?
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState(query = initialQuery ?: ""))
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private val pageSize = 50

    init {
        if (!initialQuery.isNullOrBlank()) {
            triggerSearch(initialQuery, immediate = true)
        }
    }

    fun onQueryChange(newQuery: String) {
        _uiState.value = _uiState.value.copy(query = newQuery)
        triggerSearch(newQuery, immediate = false)
    }

    fun onTargetChange(target: SearchTarget) {
        _uiState.value = _uiState.value.copy(target = target)
        triggerSearch(_uiState.value.query, immediate = true)
    }

    fun applyQuickQuery(query: String) {
        _uiState.value = _uiState.value.copy(query = query)
        triggerSearch(query, immediate = true)
    }

    fun submitNow() {
        triggerSearch(_uiState.value.query, immediate = true)
    }

    fun resolveDirectNavigation(
        suggestion: SearchSuggestion,
        onNavigate: (surahId: Int, ayahNumber: Int, page: Int) -> Unit,
        onOpenHadith: (bookId: String, hadithNumber: Int?) -> Unit
    ) {
        viewModelScope.launch {
            val settings = container.preferences.settings.first()
            val transId = settings.selectedTranslationId
            when {
                suggestion.kind == SuggestionKind.HADITH_REF -> {
                    val bookId = suggestion.directHadithBookId
                    val hNum = suggestion.directHadithNumber
                    if (bookId != null) {
                        onOpenHadith(bookId, hNum)
                    } else if (hNum != null) {
                        _uiState.value = _uiState.value.copy(
                            target = SearchTarget.HADITH,
                            query = "hadith $hNum"
                        )
                        triggerSearch("hadith $hNum", immediate = true)
                    }
                }
                suggestion.directSurahId != null -> {
                    val surahId = suggestion.directSurahId
                    val ayahNum = suggestion.directAyahNumber ?: 1
                    if (settings.arabicScript == com.example.data.prefs.ArabicScript.INDOPAK && ayahNum <= 1) {
                        onNavigate(surahId, 1, IndoPakPageCatalog.surahStartPage(surahId))
                    } else {
                        val ayah = container.quranRepository.getAyahBySurahAndNumber(surahId, ayahNum)
                        val page = ayah?.page ?: suggestion.directPage ?: 1
                        onNavigate(surahId, ayahNum, page)
                    }
                }
                suggestion.directPage != null -> {
                    val script = settings.arabicScript
                    val internalPage = if (script == com.example.data.prefs.ArabicScript.INDOPAK &&
                        suggestion.directPage in IndoPakPageCatalog.minDisplayPageFor(script)..IndoPakPageCatalog.maxDisplayPageFor(script)
                    ) {
                        IndoPakPageCatalog.internalPageFromDisplay(suggestion.directPage, script)
                    } else {
                        suggestion.directPage.coerceIn(1, IndoPakPageCatalog.totalPagesFor(script))
                    }
                    onNavigate(-1, 1, internalPage)
                }
                suggestion.directJuz != null -> {
                    val hit = container.quranRepository.findJuzStartHit(suggestion.directJuz, transId)
                    if (hit != null) {
                        onNavigate(hit.surahId, hit.number, hit.page)
                    }
                }
                suggestion.queryToApply != null -> {
                    applyQuickQuery(suggestion.queryToApply)
                }
            }
        }
    }

    private fun triggerSearch(query: String, immediate: Boolean) {
        searchJob?.cancel()
        if (query.isBlank()) {
            _uiState.value = _uiState.value.copy(
                results = emptyList(),
                hadithResults = emptyList(),
                suggestions = emptyList(),
                exactMatch = null,
                exactMatchSurah = null,
                didYouMean = null,
                usedSmartMatch = false,
                hasSearched = false,
                canLoadMore = false
            )
            return
        }
        searchJob = viewModelScope.launch {
            val initialSettings = container.preferences.settings.first()
            val maxPage = IndoPakPageCatalog.maxDisplayPageFor(initialSettings.arabicScript)
            val quickAnalysis = container.quranRepository.analyzeSearchQuery(query, maxPage, initialSettings.arabicScript)
            val booksMap = container.hadithRepository.getBooks().associateBy { it.id }
            val exactSurahQuick = quickAnalysis.exactMatch?.directSurahId?.let { id ->
                quickAnalysis.surahMatches.firstOrNull { it.surah.id == id }?.surah
                    ?: container.quranRepository.getSurah(id)
            }
            _uiState.value = _uiState.value.copy(
                suggestions = quickAnalysis.suggestions,
                exactMatch = quickAnalysis.exactMatch,
                exactMatchSurah = exactSurahQuick,
                didYouMean = quickAnalysis.didYouMeanSurah,
                hadithBooks = booksMap
            )
            if (!immediate) delay(190L)
            _uiState.value = _uiState.value.copy(isLoading = true)
            val settings = container.preferences.settings.first()
            val activeMaxPage = IndoPakPageCatalog.maxDisplayPageFor(settings.arabicScript)
            val hasTafsirs = container.quranRepository.hasCompletedTafsirDownloads()
            val result = executeQuery(
                query = query,
                target = _uiState.value.target,
                translationId = settings.selectedTranslationId,
                tafsirId = settings.selectedTafsirId,
                offset = 0,
                maxPage = activeMaxPage,
                script = settings.arabicScript
            )
            val exactSurahResolved = result.exactMatch?.directSurahId?.let { id ->
                container.quranRepository.getSurah(id)
            }
            _uiState.value = _uiState.value.copy(
                results = result.hits,
                hadithResults = result.hadithHits,
                hadithBooks = booksMap,
                suggestions = result.suggestions,
                exactMatch = result.exactMatch,
                exactMatchSurah = exactSurahResolved,
                didYouMean = result.didYouMean,
                usedSmartMatch = result.usedSmartMatch,
                hasSearched = true,
                canLoadMore = _uiState.value.target != SearchTarget.HADITH && result.hits.size >= pageSize,
                isLoading = false,
                hasDownloadedTafsirs = hasTafsirs
            )
        }
    }

    fun loadMore() {
        val current = _uiState.value
        if (current.isLoading || !current.canLoadMore || current.query.isBlank() || current.target == SearchTarget.HADITH) return
        viewModelScope.launch {
            _uiState.value = current.copy(isLoading = true)
            val settings = container.preferences.settings.first()
            val activeMaxPage = IndoPakPageCatalog.maxDisplayPageFor(settings.arabicScript)
            val more = executeQuery(
                query = current.query,
                target = current.target,
                translationId = settings.selectedTranslationId,
                tafsirId = settings.selectedTafsirId,
                offset = current.results.size,
                maxPage = activeMaxPage,
                script = settings.arabicScript
            )
            _uiState.value = _uiState.value.copy(
                results = (current.results + more.hits).distinctBy { it.globalIndex },
                canLoadMore = more.hits.size >= pageSize,
                isLoading = false
            )
        }
    }

    private data class ExecutedSearch(
        val hits: List<SearchHit>,
        val hadithHits: List<HadithEntry>,
        val suggestions: List<SearchSuggestion>,
        val exactMatch: SearchSuggestion?,
        val didYouMean: SurahEntity?,
        val usedSmartMatch: Boolean
    )

    private suspend fun executeQuery(
        query: String,
        target: SearchTarget,
        translationId: String,
        tafsirId: String,
        offset: Int,
        maxPage: Int = 604,
        script: com.example.data.prefs.ArabicScript = com.example.data.prefs.ArabicScript.UTHMANI
    ): ExecutedSearch {
        return when (target) {
            SearchTarget.ARABIC -> {
                val res = container.quranRepository.smartSearchArabic(query, translationId, pageSize, offset, maxPage, script)
                val filtered = applySurahFilter(res.hits)
                val hadithHits = if (offset == 0 && (res.analysis.hadithIntent != null || query.trim().toIntOrNull() != null)) {
                    container.hadithRepository.searchHadiths(query).take(6)
                } else {
                    emptyList()
                }
                ExecutedSearch(filtered, hadithHits, res.analysis.suggestions, res.analysis.exactMatch, res.analysis.didYouMeanSurah, res.usedSmartFallback)
            }
            SearchTarget.TRANSLATION -> {
                val res = container.quranRepository.smartSearchTranslation(query, translationId, pageSize, offset, maxPage, script)
                val filtered = applySurahFilter(res.hits)
                val hadithHits = if (offset == 0 && (res.analysis.hadithIntent != null || query.trim().toIntOrNull() != null)) {
                    container.hadithRepository.searchHadiths(query).take(6)
                } else {
                    emptyList()
                }
                ExecutedSearch(filtered, hadithHits, res.analysis.suggestions, res.analysis.exactMatch, res.analysis.didYouMeanSurah, res.usedSmartFallback)
            }
            SearchTarget.TAFSIR -> {
                val analysis = container.quranRepository.analyzeSearchQuery(query, maxPage, script)
                val raw = container.quranRepository.searchTafsir(query, tafsirId, pageSize, offset)
                ExecutedSearch(applySurahFilter(raw), emptyList(), analysis.suggestions, analysis.exactMatch, analysis.didYouMeanSurah, false)
            }
            SearchTarget.HADITH -> {
                val analysis = container.quranRepository.analyzeSearchQuery(query, maxPage, script)
                val hadithHits = container.hadithRepository.searchHadiths(query)
                ExecutedSearch(emptyList(), hadithHits, analysis.suggestions, analysis.exactMatch, analysis.didYouMeanSurah, analysis.hadithIntent != null)
            }
        }
    }

    private fun applySurahFilter(hits: List<SearchHit>): List<SearchHit> {
        return if (filterSurahId != null && filterSurahId in 1..114) {
            hits.filter { it.surahId == filterSurahId }
        } else {
            hits
        }
    }

    class Factory(
        private val container: AppContainer,
        private val filterSurahId: Int?,
        private val initialQuery: String?
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SearchViewModel(container, filterSurahId, initialQuery) as T
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    container: AppContainer,
    filterSurahId: Int? = null,
    initialQuery: String? = null,
    onBack: () -> Unit,
    onOpenHit: (surahId: Int, ayahNumber: Int, page: Int) -> Unit,
    onOpenHadith: (bookId: String, hadithNumber: Int?) -> Unit = { _, _ -> }
) {
    val viewModel: SearchViewModel = viewModel(
        factory = SearchViewModel.Factory(container, filterSurahId, initialQuery)
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalQuranColors.current
    val listState = rememberLazyListState()

    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            state.canLoadMore && lastVisible >= (state.results.size - 8).coerceAtLeast(0)
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) viewModel.loadMore()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackdropBrush())
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("search_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleIconButton(
                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                onClick = onBack,
                modifier = Modifier.testTag("search_back")
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(if (colors.isNeumorphic) neumorphicRecessedColor(colors) else colors.chip)
                    .then(
                        if (colors.isNeumorphic) {
                            Modifier.neumorphicInset(
                                cornerRadius = 28.dp,
                                isDark = colors.isDark,
                                offset = 3.5.dp,
                                blurRadius = 6.dp
                            )
                        } else {
                            Modifier
                        }
                    )
            ) {
                TextField(
                    value = state.query,
                    onValueChange = viewModel::onQueryChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_hint),
                            style = QuranTypographyTokens.Body,
                            color = colors.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.primary)
                    },
                    trailingIcon = {
                        if (state.query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onQueryChange("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.action_close))
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { viewModel.submitNow() }),
                    shape = RoundedCornerShape(28.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("search_input")
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = QuranDimens.ScreenHorizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = state.target == SearchTarget.ARABIC,
                onClick = { viewModel.onTargetChange(SearchTarget.ARABIC) },
                label = { Text(stringResource(R.string.search_in_arabic), style = QuranTypographyTokens.Label) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = colors.surface,
                    labelColor = colors.textPrimary,
                    selectedContainerColor = colors.primarySoft,
                    selectedLabelColor = colors.primary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = state.target == SearchTarget.ARABIC,
                    borderColor = colors.divider,
                    selectedBorderColor = colors.primary
                ),
                modifier = Modifier.testTag("chip_search_arabic")
            )
            FilterChip(
                selected = state.target == SearchTarget.TRANSLATION,
                onClick = { viewModel.onTargetChange(SearchTarget.TRANSLATION) },
                label = { Text(stringResource(R.string.search_in_translation), style = QuranTypographyTokens.Label) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = colors.surface,
                    labelColor = colors.textPrimary,
                    selectedContainerColor = colors.primarySoft,
                    selectedLabelColor = colors.primary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = state.target == SearchTarget.TRANSLATION,
                    borderColor = colors.divider,
                    selectedBorderColor = colors.primary
                ),
                modifier = Modifier.testTag("chip_search_translation")
            )
            FilterChip(
                selected = state.target == SearchTarget.TAFSIR,
                onClick = { viewModel.onTargetChange(SearchTarget.TAFSIR) },
                label = { Text(stringResource(R.string.search_in_tafsir), style = QuranTypographyTokens.Label) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = colors.surface,
                    labelColor = colors.textPrimary,
                    selectedContainerColor = colors.primarySoft,
                    selectedLabelColor = colors.primary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = state.target == SearchTarget.TAFSIR,
                    borderColor = colors.divider,
                    selectedBorderColor = colors.primary
                ),
                modifier = Modifier.testTag("chip_search_tafsir")
            )
            FilterChip(
                selected = state.target == SearchTarget.HADITH,
                onClick = { viewModel.onTargetChange(SearchTarget.HADITH) },
                label = { Text(stringResource(R.string.search_in_hadith), style = QuranTypographyTokens.Label) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = colors.surface,
                    labelColor = colors.textPrimary,
                    selectedContainerColor = colors.primarySoft,
                    selectedLabelColor = colors.primary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = state.target == SearchTarget.HADITH,
                    borderColor = colors.divider,
                    selectedBorderColor = colors.primary
                ),
                modifier = Modifier.testTag("chip_search_hadith")
            )
        }

        // Did-You-Mean fuzzy banner
        val fuzzySurah = state.didYouMean
        if (fuzzySurah != null && state.query.isNotBlank()) {
            Surface(
                onClick = { viewModel.applyQuickQuery(fuzzySurah.nameTransliteration) },
                shape = RoundedCornerShape(14.dp),
                color = colors.primarySoft,
                border = BorderStroke(0.8.dp, colors.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 6.dp)
                    .testTag("search_did_you_mean")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${stringResource(R.string.search_did_you_mean)} Surah ${fuzzySurah.nameTransliteration} (${fuzzySurah.nameEnglish})?",
                        style = QuranTypographyTokens.Label,
                        color = colors.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Remaining suggestions (or all suggestions when query is ambiguous, e.g., "21")
        val exactMatch = state.exactMatch
        val remainingSuggestions = if (exactMatch != null) {
            state.suggestions.filterNot { it.id == exactMatch.id }
        } else {
            state.suggestions
        }

        if (state.query.isBlank()) {
            // Empty-query discovery screen with Popular & Quick Jumps + Topic chips
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.search_popular_title),
                        style = QuranTypographyTokens.SectionTitle,
                        color = colors.textPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuranSearchEngine.POPULAR_STARTER_QUERIES.forEach { (label, hint) ->
                            StarterQueryChip(
                                title = label,
                                subtitle = hint,
                                onClick = { viewModel.applyQuickQuery(label) }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.search_topics_title),
                        style = QuranTypographyTokens.SectionTitle,
                        color = colors.textPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuranSearchEngine.TOPIC_STARTER_CHIPS.forEach { topic ->
                            StarterQueryChip(
                                title = topic,
                                subtitle = null,
                                onClick = { viewModel.applyQuickQuery(topic) }
                            )
                        }
                    }
                }
            }
        } else {
            val noResultsOverall = state.results.isEmpty() && state.hadithResults.isEmpty()
            val hasSuggestionCards = exactMatch != null || remainingSuggestions.isNotEmpty()
            if (state.hasSearched && noResultsOverall && !hasSuggestionCards && !state.isLoading) {
                val emptyMessage = when {
                    state.target == SearchTarget.TAFSIR && !state.hasDownloadedTafsirs ->
                        stringResource(R.string.search_tafsir_empty_packs)
                    state.target == SearchTarget.HADITH ->
                        stringResource(R.string.hadith_empty_search)
                    else ->
                        stringResource(R.string.search_empty, state.query)
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = emptyMessage,
                        style = QuranTypographyTokens.Body,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("search_empty_text")
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(
                        horizontal = QuranDimens.ScreenHorizontalPadding,
                        vertical = 8.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (exactMatch != null) {
                        item(key = "exact_match_${exactMatch.id}") {
                            ExactMatchHeroCard(
                                suggestion = exactMatch,
                                surah = state.exactMatchSurah,
                                onClick = {
                                    if (exactMatch.queryToApply != null) {
                                        viewModel.applyQuickQuery(exactMatch.queryToApply)
                                    } else {
                                        viewModel.resolveDirectNavigation(exactMatch, onOpenHit, onOpenHadith)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    if (remainingSuggestions.isNotEmpty()) {
                        item(key = "suggestions_header") {
                            Text(
                                text = if (exactMatch == null) {
                                    stringResource(R.string.search_suggestions_title)
                                } else {
                                    "Related"
                                },
                                style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textSecondary,
                                modifier = Modifier.padding(top = 2.dp, bottom = 0.dp)
                            )
                        }
                        itemsIndexed(
                            items = remainingSuggestions,
                            key = { idx, s -> "suggestion_${s.id}_$idx" }
                        ) { _, suggestion ->
                            SuggestionRowCard(
                                suggestion = suggestion,
                                onClick = {
                                    if (suggestion.queryToApply != null) {
                                        viewModel.applyQuickQuery(suggestion.queryToApply)
                                    } else {
                                        viewModel.resolveDirectNavigation(suggestion, onOpenHit, onOpenHadith)
                                    }
                                }
                            )
                        }
                    }
                    if (state.hasSearched) {
                        val totalShownCount = if (state.target == SearchTarget.HADITH) {
                            state.hadithResults.size
                        } else {
                            state.results.size + state.hadithResults.size
                        }
                        item(key = "results_count_row") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "$totalShownCount${if (state.canLoadMore) "+" else ""} results",
                                    style = QuranTypographyTokens.Caption,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                    if (state.hasSearched && noResultsOverall && !state.isLoading && hasSuggestionCards) {
                        item(key = "no_text_hits_note") {
                            Text(
                                text = stringResource(R.string.search_empty, state.query),
                                style = QuranTypographyTokens.Caption,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                            )
                        }
                    }
                    if (state.hadithResults.isNotEmpty()) {
                        if (state.target != SearchTarget.HADITH) {
                            item(key = "hadith_results_header") {
                                Text(
                                    text = stringResource(R.string.search_hadith_results_title),
                                    style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.primary,
                                    modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                                )
                            }
                        }
                        itemsIndexed(
                            items = state.hadithResults,
                            key = { idx, h -> "hadith_${h.bookId}_${h.hadithNumber}_$idx" }
                        ) { _, entry ->
                            HadithSearchResultCard(
                                entry = entry,
                                bookTitle = state.hadithBooks[entry.bookId]?.titleEnglish ?: entry.bookId,
                                query = state.query,
                                highlightColor = colors.primarySoft,
                                onClick = { onOpenHadith(entry.bookId, entry.hadithNumber) }
                            )
                        }
                    }
                    if (state.target != SearchTarget.HADITH) {
                        itemsIndexed(state.results, key = { idx, hit -> "${hit.globalIndex}_$idx" }) { _, hit ->
                            SearchResultCard(
                                hit = hit,
                                query = state.query,
                                highlightTranslation = state.target == SearchTarget.TRANSLATION ||
                                    state.target == SearchTarget.TAFSIR,
                                highlightColor = colors.primarySoft,
                                onClick = { onOpenHit(hit.surahId, hit.number, hit.page) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestionRowCard(
    suggestion: SearchSuggestion,
    onClick: () -> Unit
) {
    val colors = LocalQuranColors.current
    val icon = when (suggestion.kind) {
        SuggestionKind.SURAH, SuggestionKind.DID_YOU_MEAN, SuggestionKind.HADITH_REF -> Icons.AutoMirrored.Outlined.MenuBook
        SuggestionKind.PAGE, SuggestionKind.JUZ, SuggestionKind.AYAH_REF -> Icons.Outlined.Tag
        SuggestionKind.FAMOUS_VERSE -> Icons.Outlined.BookmarkBorder
        SuggestionKind.TOPIC -> Icons.Outlined.AutoAwesome
    }
    QuranCard(
        onClick = onClick,
        cornerRadius = 18.dp,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .testTag("suggestion_${suggestion.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.primarySoft,
                border = BorderStroke(0.75.dp, colors.primary.copy(alpha = 0.22f)),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = suggestion.title,
                    style = QuranTypographyTokens.SectionTitle.copy(fontSize = 15.sp),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = suggestion.subtitle,
                    style = QuranTypographyTokens.Caption,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun StarterQueryChip(
    title: String,
    subtitle: String?,
    onClick: () -> Unit
) {
    val colors = LocalQuranColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(0.85.dp, colors.divider),
        tonalElevation = 0.dp,
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("starter_chip_${title.lowercase().replace(" ", "_")}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = "• $subtitle",
                    style = QuranTypographyTokens.Caption.copy(fontSize = 11.5.sp),
                    color = colors.textSecondary
                )
            }
        }
    }
}

@Composable
private fun SearchResultCard(
    hit: SearchHit,
    query: String,
    highlightTranslation: Boolean,
    highlightColor: Color,
    onClick: () -> Unit
) {
    val colors = LocalQuranColors.current
    QuranCard(
        onClick = onClick,
        cornerRadius = 20.dp,
        modifier = Modifier.testTag("search_hit_${hit.surahId}_${hit.number}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${hit.surahNameTranslit} ${hit.surahId}:${hit.number}",
                    style = QuranTypographyTokens.Label,
                    color = colors.primary
                )
                val activeScriptForPage = LocalArabicScript.current
                val displayHitPage = if (activeScriptForPage == com.example.data.prefs.ArabicScript.INDOPAK) {
                    IndoPakPageCatalog.displayPageNumber(
                        IndoPakPageCatalog.uthmaniToIndoPakPage(hit.page, surahIdHint = hit.surahId),
                        activeScriptForPage
                    )
                } else {
                    hit.page
                }
                Text(
                    text = "${stringResource(R.string.seg_page)} $displayHitPage",
                    style = QuranTypographyTokens.Caption,
                    color = colors.textSecondary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            val activeScript = LocalArabicScript.current
            Text(
                text = ArabicDiacriticsHelper.formatForScript(hit.textUthmani, activeScript),
                style = QuranTypographyTokens.quranText(22, activeScript),
                color = colors.textPrimary,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth()
            )
            if (!hit.translationText.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                val annotated = if (highlightTranslation && query.isNotBlank()) {
                    buildHighlightedText(hit.translationText, query, highlightColor)
                } else {
                    buildAnnotatedString { append(hit.translationText) }
                }
                Text(
                    text = annotated,
                    style = QuranTypographyTokens.Caption,
                    color = colors.textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HadithSearchResultCard(
    entry: HadithEntry,
    bookTitle: String,
    query: String,
    highlightColor: Color,
    onClick: () -> Unit
) {
    val colors = LocalQuranColors.current
    val activeScript = LocalArabicScript.current
    QuranCard(
        onClick = onClick,
        cornerRadius = 20.dp,
        modifier = Modifier.testTag("search_hadith_hit_${entry.bookId}_${entry.hadithNumber}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$bookTitle #${entry.hadithNumber}",
                    style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primary
                )
                if (entry.grade.isNotBlank()) {
                    Text(
                        text = entry.grade,
                        style = QuranTypographyTokens.Caption,
                        color = colors.textSecondary
                    )
                }
            }
            if (entry.arabicText.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = ArabicDiacriticsHelper.formatForScript(entry.arabicText, activeScript),
                    style = QuranTypographyTokens.quranText(20, activeScript),
                    color = colors.textPrimary,
                    textAlign = TextAlign.End,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (entry.englishText.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                val annotated = if (query.isNotBlank()) {
                    buildHighlightedText(entry.englishText, query, highlightColor)
                } else {
                    buildAnnotatedString { append(entry.englishText) }
                }
                Text(
                    text = annotated,
                    style = QuranTypographyTokens.Caption,
                    color = colors.textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ExactMatchHeroCard(
    suggestion: SearchSuggestion,
    surah: SurahEntity?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalQuranColors.current
    val activeScript = LocalArabicScript.current
    val isDark = colors.isDark
    val heroStart = if (isDark) colors.primaryDark.copy(alpha = 0.72f) else colors.primary.copy(alpha = 0.14f)
    val heroEnd = if (isDark) colors.surface else colors.primarySoft.copy(alpha = 0.85f)
    val borderColor = colors.primary.copy(alpha = if (isDark) 0.55f else 0.42f)
    val badgeBg = colors.primary
    val badgeText = Color.White

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = colors.surface,
        border = BorderStroke(1.3.dp, borderColor),
        shadowElevation = if (colors.isClassic && !isDark) 4.dp else 0.dp,
        tonalElevation = 0.dp,
        modifier = modifier.testTag("search_exact_match_hero")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        colors = listOf(heroStart, heroEnd)
                    )
                )
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = badgeBg
                    ) {
                        Text(
                            text = when (suggestion.kind) {
                                SuggestionKind.SURAH -> "EXACT SURAH MATCH"
                                SuggestionKind.AYAH_REF -> "DIRECT AYAH"
                                SuggestionKind.HADITH_REF -> "DIRECT HADITH"
                                SuggestionKind.PAGE -> "DIRECT PAGE"
                                SuggestionKind.JUZ -> "DIRECT JUZ"
                                else -> "BEST MATCH"
                            },
                            style = QuranTypographyTokens.Caption.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                letterSpacing = 0.7.sp
                            ),
                            color = badgeText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (surah != null) {
                        Text(
                            text = ArabicDiacriticsHelper.formatForScript(surah.nameArabic, activeScript),
                            style = QuranTypographyTokens.arabicListName(activeScript).copy(fontSize = 24.sp),
                            color = colors.primary,
                            maxLines = 1
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = if (surah != null) {
                            "Surah ${surah.nameTransliteration}"
                        } else {
                            suggestion.title
                        },
                        style = QuranTypographyTokens.SectionTitle.copy(
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val detailLine = if (surah != null) {
                        val dispPage = if (activeScript == com.example.data.prefs.ArabicScript.INDOPAK) {
                            IndoPakPageCatalog.displayPageNumber(
                                IndoPakPageCatalog.surahStartPage(surah.id),
                                activeScript
                            )
                        } else {
                            surah.startPage
                        }
                        "${surah.nameEnglish} • ${surah.ayahCount} verses • ${surah.revelation} • Page $dispPage"
                    } else {
                        suggestion.subtitle
                    }
                    Text(
                        text = detailLine,
                        style = QuranTypographyTokens.Body.copy(fontSize = 13.5.sp),
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.primary
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Open",
                                style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildHighlightedText(text: String, query: String, highlight: Color) = buildAnnotatedString {
    append(text)
    val words = query.trim().split(Regex("\\s+")).filter { it.length >= 2 }.distinct()
    if (words.isEmpty()) return@buildAnnotatedString
    for (w in words) {
        var idx = text.indexOf(w, ignoreCase = true)
        while (idx >= 0) {
            addStyle(SpanStyle(background = highlight, fontWeight = FontWeight.SemiBold), idx, idx + w.length)
            idx = text.indexOf(w, startIndex = idx + w.length, ignoreCase = true)
        }
    }
}
