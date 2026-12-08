package com.example.feature.search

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.AppContainer
import com.example.R
import com.example.data.quran.SearchHit
import com.example.domain.usecase.ArabicDiacriticsHelper
import com.example.domain.usecase.ArabicNormalizer
import com.example.ui.components.CircleIconButton
import com.example.ui.components.QuranCard
import com.example.ui.components.appBackdropBrush
import com.example.ui.components.neumorphicInset
import com.example.ui.components.neumorphicRecessedColor
import com.example.ui.components.quranOuterShadow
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

enum class SearchTarget { ARABIC, TRANSLATION, TAFSIR }

data class SearchUiState(
    val query: String = "",
    val target: SearchTarget = SearchTarget.ARABIC,
    val results: List<SearchHit> = emptyList(),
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

    fun submitNow() {
        triggerSearch(_uiState.value.query, immediate = true)
    }

    private fun triggerSearch(query: String, immediate: Boolean) {
        searchJob?.cancel()
        if (query.isBlank()) {
            _uiState.value = _uiState.value.copy(results = emptyList(), hasSearched = false, canLoadMore = false)
            return
        }
        searchJob = viewModelScope.launch {
            if (!immediate) delay(200L)
            _uiState.value = _uiState.value.copy(isLoading = true)
            val settings = container.preferences.settings.first()
            val hasTafsirs = container.quranRepository.hasCompletedTafsirDownloads()
            val hits = executeQuery(query, _uiState.value.target, settings.selectedTranslationId, settings.selectedTafsirId, offset = 0)
            _uiState.value = _uiState.value.copy(
                results = hits,
                hasSearched = true,
                canLoadMore = hits.size >= pageSize,
                isLoading = false,
                hasDownloadedTafsirs = hasTafsirs
            )
        }
    }

    fun loadMore() {
        val current = _uiState.value
        if (current.isLoading || !current.canLoadMore || current.query.isBlank()) return
        viewModelScope.launch {
            _uiState.value = current.copy(isLoading = true)
            val settings = container.preferences.settings.first()
            val more = executeQuery(current.query, current.target, settings.selectedTranslationId, settings.selectedTafsirId, offset = current.results.size)
            _uiState.value = _uiState.value.copy(
                results = current.results + more,
                canLoadMore = more.size >= pageSize,
                isLoading = false
            )
        }
    }

    private suspend fun executeQuery(
        query: String,
        target: SearchTarget,
        translationId: String,
        tafsirId: String,
        offset: Int
    ): List<SearchHit> {
        val raw = when (target) {
            SearchTarget.ARABIC -> container.quranRepository.searchArabic(query, translationId, pageSize, offset)
            SearchTarget.TRANSLATION -> container.quranRepository.searchTranslation(query, translationId, pageSize, offset)
            SearchTarget.TAFSIR -> container.quranRepository.searchTafsir(query, tafsirId, pageSize, offset)
        }
        return if (filterSurahId != null && filterSurahId in 1..114) {
            raw.filter { it.surahId == filterSurahId }
        } else {
            raw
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

@Composable
fun SearchScreen(
    container: AppContainer,
    filterSurahId: Int? = null,
    initialQuery: String? = null,
    onBack: () -> Unit,
    onOpenHit: (surahId: Int, ayahNumber: Int, page: Int) -> Unit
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
                    .background(if (colors.isRainGlass || colors.isClassic) colors.chip else neumorphicRecessedColor(colors))
                    .then(
                        if (colors.isRainGlass || colors.isClassic) {
                            Modifier
                        } else {
                            Modifier.neumorphicInset(
                                cornerRadius = 28.dp,
                                isDark = colors.isDark,
                                offset = 3.5.dp,
                                blurRadius = 6.dp
                            )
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
                            color = colors.textTertiary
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
        }

        if (state.hasSearched) {
            Text(
                text = "${state.results.size}${if (state.canLoadMore) "+" else ""} results",
                style = QuranTypographyTokens.Caption,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 6.dp)
            )
        }

        if (state.hasSearched && state.results.isEmpty() && !state.isLoading) {
            val emptyMessage = if (state.target == SearchTarget.TAFSIR && !state.hasDownloadedTafsirs) {
                stringResource(R.string.search_tafsir_empty_packs)
            } else {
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
                itemsIndexed(state.results, key = { idx, hit -> "${hit.globalIndex}_$idx" }) { _, hit ->
                    SearchResultCard(
                        hit = hit,
                        query = state.query,
                        isTranslationSearch = state.target == SearchTarget.TRANSLATION || state.target == SearchTarget.TAFSIR,
                        highlightColor = colors.primarySoft,
                        onClick = { onOpenHit(hit.surahId, hit.number, hit.page) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultCard(
    hit: SearchHit,
    query: String,
    isTranslationSearch: Boolean,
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
                Text(
                    text = "${stringResource(R.string.seg_page)} ${hit.page}",
                    style = QuranTypographyTokens.Caption,
                    color = colors.textSecondary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = ArabicDiacriticsHelper.formatSilkDisplay(hit.textUthmani),
                style = QuranTypographyTokens.quranText(22),
                color = colors.textPrimary,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth()
            )
            if (!hit.translationText.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                val annotated = if (isTranslationSearch && query.isNotBlank()) {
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

private fun buildHighlightedText(text: String, query: String, highlight: Color) = buildAnnotatedString {
    append(text)
    val q = query.trim()
    if (q.isEmpty()) return@buildAnnotatedString
    var idx = text.indexOf(q, ignoreCase = true)
    while (idx >= 0) {
        addStyle(SpanStyle(background = highlight), idx, idx + q.length)
        idx = text.indexOf(q, startIndex = idx + q.length, ignoreCase = true)
    }
}
