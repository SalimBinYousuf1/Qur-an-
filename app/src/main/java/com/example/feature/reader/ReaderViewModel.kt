package com.example.feature.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.download.NetworkCheckResult
import com.example.data.prefs.ArabicScript
import com.example.data.prefs.ReadingMode
import com.example.data.prefs.UserSettings
import com.example.data.quran.AyahBoxEntity
import com.example.data.quran.AyahEntity
import com.example.data.quran.AyahWithTranslation
import com.example.data.quran.IndoPakPageCatalog
import com.example.data.quran.SurahEntity
import com.example.domain.model.TranslationPack
import com.example.domain.usecase.ArabicDiacriticsHelper
import com.example.feature.share.ShareContentData
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class SelectedAyahInfo(
    val ayah: AyahEntity,
    val surahName: String,
    val translation: String?,
    val isBookmarked: Boolean,
    val existingNote: String?
)

data class TafsirSheetState(
    val surahId: Int,
    val ayahNumber: Int,
    val ayahGlobalIndex: Int,
    val surahName: String,
    val arabicText: String,
    val translationText: String?,
    val selectedPack: TranslationPack,
    val availableTafsirs: List<TranslationPack>,
    val pageAyahs: List<AyahEntity> = emptyList(),
    val tafsirBody: String = "",
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val isOfflinePackInstalled: Boolean = false,
    val isDownloadingPack: Boolean = false,
    val downloadProgress: Int = 0,
    val downloadError: String? = null
)

data class ReaderUiState(
    val isSettingsLoaded: Boolean = false,
    val currentPage: Int = 1,
    val totalPages: Int = IndoPakPageCatalog.TOTAL_PAGES,
    val currentJuz: Int = 1,
    val currentSurah: SurahEntity? = null,
    val allSurahs: List<SurahEntity> = emptyList(),
    val pageAyahs: List<AyahEntity> = emptyList(),
    val pageBoxes: List<AyahBoxEntity> = emptyList(),
    val companionPage: Int = 0,
    val companionPageAyahs: List<AyahEntity> = emptyList(),
    val companionPageBoxes: List<AyahBoxEntity> = emptyList(),
    val pageScriptTexts: Map<Int, String> = emptyMap(),
    val companionScriptTexts: Map<Int, String> = emptyMap(),
    val textModeScriptTexts: Map<Int, String> = emptyMap(),
    val textModeAyahs: List<AyahWithTranslation> = emptyList(),
    val isPageBookmarked: Boolean = false,
    val barsVisible: Boolean = true,
    val isFocusLocked: Boolean = false,
    val landedAyahGlobalIndex: Int? = null,
    val selectedAyah: SelectedAyahInfo? = null,
    val isSelectedAyahAudioDownloaded: Boolean = false,
    val isDownloadingSelectedAyah: Boolean = false,
    val isSelectedSurahAudioDownloaded: Boolean = false,
    val showReaderSheet: Boolean = false,
    val showJumpToSurah: Boolean = false,
    val showGoToPage: Boolean = false,
    val showLiveTranslation: Boolean = false,
    val pageTranslations: List<AyahWithTranslation> = emptyList(),
    val availableTranslations: List<TranslationPack> = emptyList(),
    val isLoadingTranslations: Boolean = false,
    val editingNoteAyah: SelectedAyahInfo? = null,
    val tafsirSheet: TafsirSheetState? = null,
    val isTafsirInstalled: Boolean = false,
    val settings: UserSettings = UserSettings()
)

class ReaderViewModel(
    private val container: AppContainer,
    initialSurahId: Int,
    initialAyahNumber: Int,
    initialPage: Int,
    modeOverride: ReadingMode?,
    highlightLanding: Boolean = false
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReaderUiState())
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ReaderEvent>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    private var currentTranslationId: String = "en.sahih"
    private var currentScript: ArabicScript = ArabicScript.INDOPAK
    private var isInitialized: Boolean = false
    private var lastLoadedTextSurahId: Int = -1
    private var tafsirLoadJob: Job? = null
    private var scriptPrefetchJob: Job? = null
    private var liveTranslationJob: Job? = null
    private var landingHighlightJob: Job? = null
    private val countedPagesThisSession = mutableSetOf<Int>()

    fun triggerLandingHighlight(ayahGlobalIndex: Int, durationMs: Long = 5000L) {
        landingHighlightJob?.cancel()
        if (_uiState.value.landedAyahGlobalIndex != null) {
            _uiState.value = _uiState.value.copy(landedAyahGlobalIndex = null)
        }
    }

    init {
        viewModelScope.launch {
            if (modeOverride != null) {
                container.preferences.setReadingMode(modeOverride)
            }
            val surahs = container.quranRepository.getAllSurahs()
            container.preferences.settings.collectLatest { settings ->
                if (!isInitialized) {
                    isInitialized = true
                    currentTranslationId = settings.selectedTranslationId
                    currentScript = settings.arabicScript
                    val initialTotal = IndoPakPageCatalog.totalPagesFor(currentScript)
                    val resolvedPage = when {
                        initialSurahId == -1 && initialPage in 1..initialTotal -> initialPage
                        currentScript == ArabicScript.INDOPAK -> {
                            when {
                                initialSurahId in 1..114 && initialAyahNumber > 1 -> {
                                    val ayah = container.quranRepository.getAyahBySurahAndNumber(initialSurahId, initialAyahNumber)
                                    val uPage = ayah?.page ?: surahs.firstOrNull { it.id == initialSurahId }?.startPage ?: 1
                                    IndoPakPageCatalog.uthmaniToIndoPakPage(uPage, initialSurahId, ayah?.juz)
                                }
                                initialSurahId in 1..114 -> {
                                    val surahStart = surahs.firstOrNull { it.id == initialSurahId }?.startPage
                                    val ipSurahStart = IndoPakPageCatalog.surahStartPage(initialSurahId)
                                    if (initialPage <= 0 || initialPage == surahStart || initialPage == ipSurahStart) {
                                        ipSurahStart
                                    } else {
                                        val uPage = initialPage.coerceIn(1, 604)
                                        val pageInfo = container.quranRepository.getPage(uPage)
                                        IndoPakPageCatalog.uthmaniToIndoPakPage(uPage, initialSurahId, pageInfo?.juz)
                                    }
                                }
                                initialPage in 1..initialTotal -> initialPage
                                else -> 1
                            }
                        }
                        initialPage in 1..604 -> initialPage
                        initialSurahId in 1..114 -> {
                            val ayah = container.quranRepository.getAyahBySurahAndNumber(initialSurahId, initialAyahNumber)
                            ayah?.page ?: surahs.firstOrNull { it.id == initialSurahId }?.startPage ?: 1
                        }
                        else -> 1
                    }
                    val tafsirPack = container.catalogRepository.getTafsir(settings.selectedTafsirId)
                        ?: container.catalogRepository.getTafsirs().firstOrNull()
                    val tafsirInstalled = tafsirPack?.let { container.downloadRepository.isPackInstalled(it) } ?: false
                    _uiState.value = _uiState.value.copy(
                        allSurahs = surahs,
                        totalPages = initialTotal,
                        settings = settings,
                        isTafsirInstalled = tafsirInstalled
                    )
                    loadPage(resolvedPage, initialSurahId.takeIf { it in 1..114 })
                    _uiState.value = _uiState.value.copy(isSettingsLoaded = true)
                    return@collectLatest
                }

                val transChanged = settings.selectedTranslationId != currentTranslationId
                val prevScript = currentScript
                val scriptChanged = settings.arabicScript != prevScript
                currentTranslationId = settings.selectedTranslationId
                currentScript = settings.arabicScript
                val nextTotal = IndoPakPageCatalog.totalPagesFor(currentScript)
                val tafsirPack = container.catalogRepository.getTafsir(settings.selectedTafsirId)
                    ?: container.catalogRepository.getTafsirs().firstOrNull()
                val tafsirInstalled = tafsirPack?.let { container.downloadRepository.isPackInstalled(it) } ?: false
                _uiState.value = _uiState.value.copy(
                    settings = settings,
                    totalPages = nextTotal,
                    isTafsirInstalled = tafsirInstalled
                )
                if (scriptChanged) {
                    val curPage = _uiState.value.currentPage
                    val convertedPage = when {
                        currentScript == ArabicScript.INDOPAK && prevScript != ArabicScript.INDOPAK ->
                            IndoPakPageCatalog.uthmaniToIndoPakPage(
                                uthmaniPage = curPage,
                                surahIdHint = _uiState.value.currentSurah?.id,
                                juzHint = _uiState.value.currentJuz
                            )
                        currentScript != ArabicScript.INDOPAK && prevScript == ArabicScript.INDOPAK ->
                            IndoPakPageCatalog.indoPakToUthmaniPage(curPage)
                        else -> curPage.coerceIn(1, nextTotal)
                    }
                    loadPage(convertedPage)
                }
                if (settings.readingMode == ReadingMode.TEXT &&
                    (transChanged || scriptChanged || lastLoadedTextSurahId != _uiState.value.currentSurah?.id)
                ) {
                    _uiState.value.currentSurah?.id?.let { loadTextModeSurah(it, settings.selectedTranslationId) }
                }
                if (transChanged && _uiState.value.showLiveTranslation) {
                    reloadLivePageTranslations()
                }
            }
        }

        // Observe live download changes to sync tafsir progress and offline badges
        viewModelScope.launch {
            container.downloadRepository.observeAllDownloads().collectLatest { downloads ->
                val currentSheet = _uiState.value.tafsirSheet
                val selectedPackId = currentSheet?.selectedPack?.id ?: _uiState.value.settings.selectedTafsirId
                val dl = downloads.firstOrNull { it.packId == selectedPackId }
                val installed = dl?.status == com.example.data.user.DownloadStatus.COMPLETED.name
                val downloading = dl?.status == com.example.data.user.DownloadStatus.DOWNLOADING.name
                val pct = dl?.progressPercent ?: 0
                _uiState.value = _uiState.value.copy(
                    isTafsirInstalled = installed,
                    tafsirSheet = currentSheet?.copy(
                        isOfflinePackInstalled = installed,
                        isDownloadingPack = downloading,
                        downloadProgress = pct,
                        downloadError = if (downloading || installed) null else currentSheet.downloadError
                    )
                )
            }
        }

        // Observe page bookmark changes
        viewModelScope.launch {
            container.userRepository.observeBookmarks().collectLatest {
                val pg = _uiState.value.currentPage
                val bm = container.userRepository.isPageBookmarked(pg)
                val sel = _uiState.value.selectedAyah
                val updatedSel = sel?.copy(isBookmarked = container.userRepository.isAyahBookmarked(sel.ayah.globalIndex))
                _uiState.value = _uiState.value.copy(
                    isPageBookmarked = bm,
                    selectedAyah = updatedSel
                )
            }
        }

        // Follow audio in reader
        viewModelScope.launch {
            container.audioController.state.collectLatest { audioState ->
                if (audioState.isActive && audioState.isPlaying && _uiState.value.settings.followAudioInReader) {
                    val ayah = container.quranRepository.getAyah(audioState.currentAyahGlobalIndex)
                    if (ayah != null) {
                        val targetPage = if (_uiState.value.settings.arabicScript == ArabicScript.INDOPAK) {
                            IndoPakPageCatalog.uthmaniToIndoPakPage(ayah.page, ayah.surahId, ayah.juz)
                        } else {
                            ayah.page
                        }
                        if (targetPage != _uiState.value.currentPage) {
                            loadPage(targetPage)
                        }
                    }
                }
            }
        }
    }

    fun onPageSelected(page: Int) {
        val maxPage = _uiState.value.totalPages
        if (page !in 1..maxPage || page == _uiState.value.currentPage) return
        viewModelScope.launch {
            loadPage(page)
            if (countedPagesThisSession.add(page)) {
                container.preferences.recordDailyPageRead()
            }
        }
    }

    fun toggleHifzHideText() {
        val next = !_uiState.value.settings.hifzHideText
        viewModelScope.launch {
            container.preferences.setHifzHideText(next)
        }
    }

    fun toggleTajweedHints() {
        val next = !_uiState.value.settings.showTajweedHints
        viewModelScope.launch {
            container.preferences.setShowTajweedHints(next)
        }
    }

    private suspend fun loadPage(page: Int, preferredSurahId: Int? = null) {
        val activeScript = _uiState.value.settings.arabicScript
        val totalPages = IndoPakPageCatalog.totalPagesFor(activeScript)
        val safePage = page.coerceIn(1, totalPages)
        val isIndoPak = activeScript == ArabicScript.INDOPAK
        val uthmaniPage = if (isIndoPak) IndoPakPageCatalog.indoPakToUthmaniPage(safePage) else safePage

        val pageEntity = container.quranRepository.getPage(uthmaniPage)
        val ayahsOnPage = container.quranRepository.getAyahsOnPage(uthmaniPage)
        val boxes = if (isIndoPak) emptyList() else container.quranRepository.getBoxesForPage(uthmaniPage)
        val isBookmarked = container.userRepository.isPageBookmarked(safePage)
        val surahs = _uiState.value.allSurahs.ifEmpty { container.quranRepository.getAllSurahs() }

        val oddRight = if (safePage % 2 == 1) safePage else (safePage - 1).coerceAtLeast(1)
        val evenLeft = (oddRight + 1).coerceAtMost(totalPages)
        val companion = if (safePage == oddRight) evenLeft else oddRight
        val compUthmani = if (isIndoPak) IndoPakPageCatalog.indoPakToUthmaniPage(companion) else companion
        val compAyahs = if (companion != safePage) container.quranRepository.getAyahsOnPage(compUthmani) else emptyList()
        val compBoxes = if (companion != safePage && !isIndoPak) container.quranRepository.getBoxesForPage(compUthmani) else emptyList()

        val firstAyah = ayahsOnPage.firstOrNull()
        val surahId = preferredSurahId ?: if (isIndoPak) {
            IndoPakPageCatalog.surahForPage(safePage)
        } else {
            firstAyah?.surahId ?: 1
        }
        val surah = surahs.firstOrNull { it.id == surahId } ?: surahs.firstOrNull()
        val juz = if (isIndoPak) {
            IndoPakPageCatalog.juzForPage(safePage)
        } else {
            pageEntity?.juz ?: firstAyah?.juz ?: 1
        }
        val pageScripts = resolveScriptMap(ayahsOnPage, activeScript)
        val compScripts = resolveScriptMap(compAyahs, activeScript)

        _uiState.value = _uiState.value.copy(
            currentPage = safePage,
            totalPages = totalPages,
            currentJuz = juz,
            currentSurah = surah,
            allSurahs = surahs,
            pageAyahs = ayahsOnPage,
            pageBoxes = boxes,
            companionPage = companion,
            companionPageAyahs = compAyahs,
            companionPageBoxes = compBoxes,
            pageScriptTexts = pageScripts,
            companionScriptTexts = compScripts,
            isPageBookmarked = isBookmarked
        )

        if (!isIndoPak) {
            scheduleScriptPrefetch(
                listOf(uthmaniPage, compUthmani, (uthmaniPage + 1).coerceAtMost(604), (uthmaniPage - 1).coerceAtLeast(1))
            )
        }

        if (firstAyah != null) {
            container.userRepository.saveProgress(firstAyah.globalIndex, uthmaniPage, firstAyah.surahId)
        }
        if (_uiState.value.settings.readingMode == ReadingMode.TEXT) {
            loadTextModeSurah(surahId, currentTranslationId)
        }
        if (_uiState.value.showLiveTranslation) {
            reloadLivePageTranslations()
        }
    }

    private suspend fun resolveScriptMap(
        ayahs: List<AyahEntity>,
        script: ArabicScript
    ): Map<Int, String> {
        if (ayahs.isEmpty() || script == ArabicScript.UTHMANI) return emptyMap()
        val cached = container.quranRepository.getScriptTextsForIndices(ayahs.map { it.globalIndex }, script)
        return ayahs.associate { ayah ->
            ayah.globalIndex to (cached[ayah.globalIndex] ?: ArabicDiacriticsHelper.formatForScript(ayah.textUthmani, script))
        }
    }

    private suspend fun refreshActivePageScriptTexts() {
        val state = _uiState.value
        val script = state.settings.arabicScript
        val pageScripts = resolveScriptMap(state.pageAyahs, script)
        val compScripts = resolveScriptMap(state.companionPageAyahs, script)
        _uiState.value = _uiState.value.copy(
            pageScriptTexts = pageScripts,
            companionScriptTexts = compScripts
        )
        if (script == ArabicScript.IMLAEI) {
            scheduleScriptPrefetch(
                listOf(
                    state.currentPage,
                    state.companionPage,
                    (state.currentPage + 1).coerceAtMost(604),
                    (state.currentPage - 1).coerceAtLeast(1)
                ).filter { it in 1..604 }
            )
        }
    }

    private fun scheduleScriptPrefetch(pages: List<Int>) {
        if (_uiState.value.settings.arabicScript == ArabicScript.UTHMANI) return
        scriptPrefetchJob?.cancel()
        scriptPrefetchJob = viewModelScope.launch {
            val inserted = container.downloadRepository.prefetchScriptTextsForPages(pages)
            if (inserted) {
                val state = _uiState.value
                val script = state.settings.arabicScript
                _uiState.value = state.copy(
                    pageScriptTexts = resolveScriptMap(state.pageAyahs, script),
                    companionScriptTexts = resolveScriptMap(state.companionPageAyahs, script)
                )
            }
        }
    }

    suspend fun loadScriptPageData(page: Int, script: ArabicScript): Pair<List<AyahEntity>, Map<Int, String>> {
        val queryPage = if (script == ArabicScript.INDOPAK) {
            IndoPakPageCatalog.indoPakToUthmaniPage(page)
        } else {
            page.coerceIn(1, 604)
        }
        val ayahs = container.quranRepository.getAyahsOnPage(queryPage)
        val map = resolveScriptMap(ayahs, script)
        return ayahs to map
    }

    fun openSurah(surahId: Int, ayahNumber: Int = 1, highlightLanding: Boolean = false) {
        viewModelScope.launch {
            val activeScript = _uiState.value.settings.arabicScript
            val ayah = container.quranRepository.getAyahBySurahAndNumber(surahId, ayahNumber)
            val targetPage = if (activeScript == ArabicScript.INDOPAK) {
                if (ayahNumber <= 1) {
                    IndoPakPageCatalog.surahStartPage(surahId)
                } else {
                    val uPage = ayah?.page ?: _uiState.value.allSurahs.firstOrNull { it.id == surahId }?.startPage ?: 1
                    IndoPakPageCatalog.uthmaniToIndoPakPage(uPage, surahId, ayah?.juz)
                }
            } else {
                ayah?.page ?: _uiState.value.allSurahs.firstOrNull { it.id == surahId }?.startPage ?: 1
            }
            loadPage(targetPage, surahId)
            _uiState.value = _uiState.value.copy(showJumpToSurah = false)
        }
    }

    private suspend fun loadTextModeSurah(surahId: Int, translationId: String) {
        lastLoadedTextSurahId = surahId
        val list = container.quranRepository.getAyahsWithTranslation(surahId, translationId)
        val script = _uiState.value.settings.arabicScript
        val scriptMap = if (script == ArabicScript.UTHMANI || list.isEmpty()) {
            emptyMap()
        } else {
            val cached = container.quranRepository.getScriptTextsForIndices(list.map { it.globalIndex }, script)
            list.associate { item ->
                item.globalIndex to (cached[item.globalIndex] ?: ArabicDiacriticsHelper.formatForScript(item.textUthmani, script))
            }
        }
        _uiState.value = _uiState.value.copy(
            textModeAyahs = list,
            textModeScriptTexts = scriptMap
        )
    }

    fun toggleBars() {
        if (_uiState.value.isFocusLocked) return
        _uiState.value = _uiState.value.copy(barsVisible = !_uiState.value.barsVisible)
    }

    fun hideBars() {
        if (!_uiState.value.barsVisible) return
        _uiState.value = _uiState.value.copy(barsVisible = false)
    }

    fun setFocusLocked(locked: Boolean) {
        _uiState.value = _uiState.value.copy(
            isFocusLocked = locked,
            barsVisible = !locked,
            showReaderSheet = if (locked) false else _uiState.value.showReaderSheet
        )
    }

    fun toggleFocusLock() {
        setFocusLocked(!_uiState.value.isFocusLocked)
    }

    fun selectAyahByTap(normX: Float, normY: Float): Boolean {
        return selectAyahByTapOnPage(_uiState.value.currentPage, normX, normY)
    }

    fun selectAyahByTapOnPage(page: Int, normX: Float, normY: Float): Boolean {
        val activeScript = _uiState.value.settings.arabicScript
        val scriptBoxes = if (activeScript != ArabicScript.UTHMANI) {
            container.hdPageManager.cachedBoxesOrNull(page, activeScript)
        } else {
            null
        }
        val boxes: List<AyahBoxEntity>
        val ayahs: List<AyahEntity>
        if (page == _uiState.value.currentPage) {
            boxes = scriptBoxes ?: _uiState.value.pageBoxes
            ayahs = _uiState.value.pageAyahs
        } else if (page == _uiState.value.companionPage) {
            boxes = scriptBoxes ?: _uiState.value.companionPageBoxes
            ayahs = _uiState.value.companionPageAyahs
        } else {
            return false
        }
        val hit = boxes.firstOrNull { b ->
            normX >= (b.x - 0.018f) && normX <= (b.x + b.width + 0.018f) &&
                normY >= (b.y - 0.012f) && normY <= (b.y + b.height + 0.012f)
        } ?: return false
        val ayah = ayahs.firstOrNull { it.globalIndex == hit.ayahGlobalIndex } ?: return false
        selectAyah(ayah)
        return true
    }

    fun selectAyah(ayah: AyahEntity) {
        viewModelScope.launch {
            val surah = _uiState.value.allSurahs.firstOrNull { it.id == ayah.surahId }
            val transId = currentTranslationId.let { if (it == "none") "en.sahih" else it }
            val trans = container.downloadRepository.fetchOrCacheTranslationForAyah(
                translationId = transId,
                surahId = ayah.surahId,
                ayahNumber = ayah.number,
                globalIndex = ayah.globalIndex
            ) ?: container.quranRepository.getTranslationText("en.sahih", ayah.globalIndex)
            val bm = container.userRepository.isAyahBookmarked(ayah.globalIndex)
            val note = container.userRepository.getNoteForAyah(ayah.globalIndex)?.text
            val reciterId = _uiState.value.settings.selectedReciterId
            val ayahDl = container.downloadRepository.isAyahAudioDownloaded(reciterId, ayah.surahId, ayah.number)
            val surahDl = container.downloadRepository.isSurahDownloaded(reciterId, ayah.surahId)
            val script = _uiState.value.settings.arabicScript
            val surahName = if (_uiState.value.settings.language == "ar") {
                surah?.nameArabic?.let { ArabicDiacriticsHelper.formatForScript(it, script) } ?: ""
            } else {
                surah?.nameTransliteration ?: ""
            }
            landingHighlightJob?.cancel()
            _uiState.value = _uiState.value.copy(
                landedAyahGlobalIndex = null,
                selectedAyah = SelectedAyahInfo(
                    ayah = ayah,
                    surahName = surahName,
                    translation = trans,
                    isBookmarked = bm,
                    existingNote = note
                ),
                isSelectedAyahAudioDownloaded = ayahDl,
                isSelectedSurahAudioDownloaded = surahDl,
                isDownloadingSelectedAyah = false
            )
            container.userRepository.saveProgress(ayah.globalIndex, ayah.page, ayah.surahId)
        }
    }

    fun downloadSelectedAyahAudio(onResult: (Result<java.io.File>) -> Unit) {
        val sel = _uiState.value.selectedAyah ?: return
        if (_uiState.value.isDownloadingSelectedAyah) return
        val reciter = container.catalogRepository.getReciter(_uiState.value.settings.selectedReciterId)
        _uiState.value = _uiState.value.copy(isDownloadingSelectedAyah = true)
        viewModelScope.launch {
            val res = container.downloadRepository.downloadSingleAyahAudio(
                reciter = reciter,
                surahId = sel.ayah.surahId,
                ayahNumber = sel.ayah.number
            )
            _uiState.value = _uiState.value.copy(
                isDownloadingSelectedAyah = false,
                isSelectedAyahAudioDownloaded = res.isSuccess
            )
            onResult(res)
        }
    }

    fun downloadSelectedSurahAudio(onMessage: (String) -> Unit) {
        val sel = _uiState.value.selectedAyah ?: return
        val reciter = container.catalogRepository.getReciter(_uiState.value.settings.selectedReciterId)
        onMessage("Downloading ${sel.surahName}...")
        container.downloadRepository.startSurahDownload(
            reciter = reciter,
            surahId = sel.ayah.surahId,
            onFailureMessage = onMessage
        )
    }

    fun dismissSelectedAyah() {
        _uiState.value = _uiState.value.copy(selectedAyah = null, isDownloadingSelectedAyah = false)
    }

    fun togglePageBookmark() {
        viewModelScope.launch {
            val pg = _uiState.value.currentPage
            val surahId = _uiState.value.currentSurah?.id ?: 1
            val added = container.userRepository.togglePageBookmark(pg, surahId)
            _uiState.value = _uiState.value.copy(isPageBookmarked = added)
            _events.tryEmit(ReaderEvent.BookmarkToggled(added, isPage = true, page = pg, surahId = surahId, ayah = null))
        }
    }

    fun toggleSelectedAyahBookmark() {
        val sel = _uiState.value.selectedAyah ?: return
        viewModelScope.launch {
            val added = container.userRepository.toggleAyahBookmark(
                sel.ayah.globalIndex,
                sel.ayah.page,
                sel.ayah.surahId,
                sel.ayah.number
            )
            _uiState.value = _uiState.value.copy(selectedAyah = sel.copy(isBookmarked = added))
            _events.tryEmit(
                ReaderEvent.BookmarkToggled(
                    added = added,
                    isPage = false,
                    page = sel.ayah.page,
                    surahId = sel.ayah.surahId,
                    ayah = sel.ayah
                )
            )
        }
    }

    fun undoBookmarkToggle(event: ReaderEvent.BookmarkToggled) {
        viewModelScope.launch {
            if (event.isPage) {
                container.userRepository.togglePageBookmark(event.page, event.surahId)
            } else if (event.ayah != null) {
                container.userRepository.toggleAyahBookmark(
                    event.ayah.globalIndex,
                    event.ayah.page,
                    event.ayah.surahId,
                    event.ayah.number
                )
            }
        }
    }

    fun playFromPageTop(onNeedsDownload: (Int) -> Unit) {
        val preferredSurahId = _uiState.value.currentSurah?.id
        val ayahs = _uiState.value.pageAyahs
        val ayah = ayahs.firstOrNull { it.surahId == preferredSurahId } ?: ayahs.firstOrNull() ?: return
        playFromAyah(ayah, onNeedsDownload)
    }

    fun playSingleAyah(ayah: AyahEntity, onError: (String) -> Unit) {
        viewModelScope.launch {
            landingHighlightJob?.cancel()
            _uiState.value = _uiState.value.copy(landedAyahGlobalIndex = ayah.globalIndex)
            val res = container.audioController.playSingleAyah(ayah.surahId, ayah.number)
            res.onFailure { err ->
                onError(err.message ?: "Could not play this ayah.")
            }
        }
    }

    fun playFromAyah(ayah: AyahEntity, onNeedsDownload: (Int) -> Unit) {
        viewModelScope.launch {
            val reciterId = _uiState.value.settings.selectedReciterId
            if (container.downloadRepository.isSurahDownloading(reciterId, ayah.surahId)) {
                _events.tryEmit(ReaderEvent.AudioDownloadingInProgress)
                return@launch
            }
            landingHighlightJob?.cancel()
            _uiState.value = _uiState.value.copy(landedAyahGlobalIndex = null)
            val played = container.audioController.playSurah(ayah.surahId, ayah.number)
            if (!played) {
                // Play just this single ayah immediately without forcing a full Surah download
                val singleRes = container.audioController.playSingleAyah(ayah.surahId, ayah.number)
                singleRes.onFailure {
                    onNeedsDownload(ayah.surahId)
                }
            }
        }
    }

    fun setShowReaderSheet(show: Boolean) {
        _uiState.value = _uiState.value.copy(showReaderSheet = show)
    }

    fun setShowJumpToSurah(show: Boolean) {
        _uiState.value = _uiState.value.copy(showJumpToSurah = show)
    }

    fun setShowGoToPage(show: Boolean) {
        _uiState.value = _uiState.value.copy(showGoToPage = show)
    }

    fun setShowLiveTranslation(show: Boolean) {
        _uiState.value = _uiState.value.copy(showLiveTranslation = show)
        if (show) {
            reloadLivePageTranslations()
        }
    }

    fun switchTranslationEdition(packId: String) {
        viewModelScope.launch {
            currentTranslationId = packId
            container.preferences.setSelectedTranslationId(packId)
            reloadLivePageTranslations(packId)
        }
    }

    private fun reloadLivePageTranslations(translationIdOverride: String? = null) {
        liveTranslationJob?.cancel()
        liveTranslationJob = viewModelScope.launch {
            val state = _uiState.value
            val ayahs = state.pageAyahs
            val requestedId = translationIdOverride ?: state.settings.selectedTranslationId
            val effectiveId = if (requestedId == "none") "en.sahih" else requestedId
            if (ayahs.isEmpty()) {
                _uiState.value = _uiState.value.copy(
                    pageTranslations = emptyList(),
                    isLoadingTranslations = false
                )
                return@launch
            }
            _uiState.value = _uiState.value.copy(isLoadingTranslations = true)
            val transMap = container.quranRepository.getTranslationsForIndices(
                translationId = effectiveId,
                globalIndices = ayahs.map { it.globalIndex }
            ).toMutableMap()
            // Live online fallback for Urdu & other non-bundled translations not yet downloaded offline
            if (effectiveId != "en.sahih" && transMap.size < ayahs.size) {
                for (ayah in ayahs) {
                    if (transMap[ayah.globalIndex].isNullOrBlank()) {
                        val fetched = container.downloadRepository.fetchOrCacheTranslationForAyah(
                            translationId = effectiveId,
                            surahId = ayah.surahId,
                            ayahNumber = ayah.number,
                            globalIndex = ayah.globalIndex
                        )
                        if (!fetched.isNullOrBlank()) {
                            transMap[ayah.globalIndex] = fetched
                        }
                    }
                }
            }
            val list = ayahs.map { ayah ->
                AyahWithTranslation(
                    globalIndex = ayah.globalIndex,
                    surahId = ayah.surahId,
                    number = ayah.number,
                    page = ayah.page,
                    juz = ayah.juz,
                    hizb = ayah.hizb,
                    textUthmani = state.pageScriptTexts[ayah.globalIndex]
                        ?: ArabicDiacriticsHelper.formatForScript(ayah.textUthmani, state.settings.arabicScript),
                    textNormalized = ayah.textNormalized,
                    isSajdah = ayah.isSajdah,
                    sajdahType = ayah.sajdahType,
                    translationText = transMap[ayah.globalIndex]
                )
            }
            val allPacks = container.catalogRepository.getTranslations()
            _uiState.value = _uiState.value.copy(
                pageTranslations = list,
                availableTranslations = allPacks,
                isLoadingTranslations = false
            )
        }
    }

    fun toggleNightMode() {
        viewModelScope.launch {
            container.preferences.setNightMode(!_uiState.value.settings.nightMode)
        }
    }

    fun togglePageView() {
        viewModelScope.launch {
            container.preferences.setTwoPageLandscape(!_uiState.value.settings.twoPageLandscape)
        }
    }

    fun setArabicScript(script: ArabicScript) {
        viewModelScope.launch {
            container.preferences.setArabicScript(script)
        }
    }

    fun openNoteEditorForSelectedOrPage() {
        viewModelScope.launch {
            val sel = _uiState.value.selectedAyah
            if (sel != null) {
                _uiState.value = _uiState.value.copy(
                    editingNoteAyah = sel,
                    selectedAyah = null,
                    showReaderSheet = false
                )
                return@launch
            }
            val first = _uiState.value.pageAyahs.firstOrNull() ?: return@launch
            val surah = _uiState.value.allSurahs.firstOrNull { it.id == first.surahId }
            val existing = container.userRepository.getNoteForAyah(first.globalIndex)?.text
            _uiState.value = _uiState.value.copy(
                editingNoteAyah = SelectedAyahInfo(
                    ayah = first,
                    surahName = surah?.nameTransliteration ?: "",
                    translation = null,
                    isBookmarked = false,
                    existingNote = existing
                ),
                showReaderSheet = false
            )
        }
    }

    fun dismissNoteEditor() {
        _uiState.value = _uiState.value.copy(editingNoteAyah = null)
    }

    fun saveNote(text: String) {
        val info = _uiState.value.editingNoteAyah ?: return
        viewModelScope.launch {
            container.userRepository.saveNote(
                ayahGlobalIndex = info.ayah.globalIndex,
                surahId = info.ayah.surahId,
                ayahNumber = info.ayah.number,
                text = text
            )
            _uiState.value = _uiState.value.copy(editingNoteAyah = null)
        }
    }

    fun openTafsir(targetAyah: AyahEntity? = null) {
        val state = _uiState.value
        val ayah = targetAyah
            ?: state.selectedAyah?.ayah
            ?: state.pageAyahs.firstOrNull { it.surahId == state.currentSurah?.id }
            ?: state.pageAyahs.firstOrNull()
            ?: return
        val allTafsirs = container.catalogRepository.getTafsirs()
        val pack = container.catalogRepository.getTafsir(state.settings.selectedTafsirId)
            ?: allTafsirs.firstOrNull()
        if (pack == null) {
            _events.tryEmit(ReaderEvent.ShowTafsirMissing)
            return
        }
        val surah = state.allSurahs.firstOrNull { it.id == ayah.surahId }
        val script = state.settings.arabicScript
        val surahName = if (state.settings.language == "ar") {
            surah?.nameArabic?.let { ArabicDiacriticsHelper.formatForScript(it, script) } ?: ""
        } else {
            surah?.nameTransliteration ?: ""
        }
        val ayahArabic = state.pageScriptTexts[ayah.globalIndex]
            ?: state.companionScriptTexts[ayah.globalIndex]
            ?: ArabicDiacriticsHelper.formatForScript(ayah.textUthmani, script)
        _uiState.value = state.copy(
            showReaderSheet = false,
            selectedAyah = null,
            tafsirSheet = TafsirSheetState(
                surahId = ayah.surahId,
                ayahNumber = ayah.number,
                ayahGlobalIndex = ayah.globalIndex,
                surahName = surahName,
                arabicText = ayahArabic,
                translationText = null,
                selectedPack = pack,
                availableTafsirs = allTafsirs,
                pageAyahs = state.pageAyahs,
                isLoading = true
            )
        )
        loadTafsirContent(ayah, pack)
    }

    fun selectTafsirAyah(ayah: AyahEntity) {
        val current = _uiState.value.tafsirSheet ?: return
        if (ayah.globalIndex == current.ayahGlobalIndex) return
        loadTafsirContent(ayah, current.selectedPack)
    }

    fun switchTafsirEdition(packId: String) {
        val current = _uiState.value.tafsirSheet ?: return
        val pack = current.availableTafsirs.firstOrNull { it.id == packId }
            ?: container.catalogRepository.getTafsir(packId)
            ?: return
        viewModelScope.launch {
            container.preferences.setSelectedTafsirId(pack.id)
            val ayah = container.quranRepository.getAyah(current.ayahGlobalIndex) ?: return@launch
            loadTafsirContent(ayah, pack)
        }
    }

    fun navigateTafsirAyah(delta: Int) {
        val current = _uiState.value.tafsirSheet ?: return
        val nextGlobal = (current.ayahGlobalIndex + delta).coerceIn(1, 6236)
        if (nextGlobal == current.ayahGlobalIndex) return
        viewModelScope.launch {
            val ayah = container.quranRepository.getAyah(nextGlobal) ?: return@launch
            loadTafsirContent(ayah, current.selectedPack)
        }
    }

    fun retryTafsirLoad() {
        val current = _uiState.value.tafsirSheet ?: return
        viewModelScope.launch {
            val ayah = container.quranRepository.getAyah(current.ayahGlobalIndex) ?: return@launch
            loadTafsirContent(ayah, current.selectedPack)
        }
    }

    fun downloadSelectedTafsirOffline() {
        val current = _uiState.value.tafsirSheet ?: return
        if (current.isOfflinePackInstalled || current.isDownloadingPack) return
        val pack = current.selectedPack
        _uiState.value = _uiState.value.copy(
            tafsirSheet = current.copy(
                isDownloadingPack = true,
                downloadProgress = 1,
                downloadError = null
            )
        )
        container.downloadRepository.startTranslationPackDownload(
            pack = pack,
            onComplete = { res ->
                val latestSheet = _uiState.value.tafsirSheet
                if (latestSheet != null && latestSheet.selectedPack.id == pack.id) {
                    if (res.isSuccess) {
                        _uiState.value = _uiState.value.copy(
                            tafsirSheet = latestSheet.copy(
                                isDownloadingPack = false,
                                downloadProgress = 100,
                                isOfflinePackInstalled = true,
                                downloadError = null
                            )
                        )
                        retryTafsirLoad()
                    } else {
                        val errMsg = res.exceptionOrNull()?.message?.takeIf { it.isNotBlank() }
                            ?: "Download failed. Check connection and try again."
                        _uiState.value = _uiState.value.copy(
                            tafsirSheet = latestSheet.copy(
                                isDownloadingPack = false,
                                downloadProgress = 0,
                                isOfflinePackInstalled = false,
                                downloadError = errMsg
                            )
                        )
                    }
                }
            }
        )
    }

    fun cancelTafsirDownload() {
        val current = _uiState.value.tafsirSheet ?: return
        container.downloadRepository.cancelDownload(current.selectedPack.id)
        _uiState.value = _uiState.value.copy(
            tafsirSheet = current.copy(
                isDownloadingPack = false,
                downloadProgress = 0,
                downloadError = null
            )
        )
    }

    private fun loadTafsirContent(ayah: AyahEntity, pack: TranslationPack) {
        tafsirLoadJob?.cancel()
        tafsirLoadJob = viewModelScope.launch {
            val surah = _uiState.value.allSurahs.firstOrNull { it.id == ayah.surahId }
                ?: container.quranRepository.getSurah(ayah.surahId)
            val script = _uiState.value.settings.arabicScript
            val surahName = if (_uiState.value.settings.language == "ar") {
                surah?.nameArabic?.let { ArabicDiacriticsHelper.formatForScript(it, script) } ?: ""
            } else {
                surah?.nameTransliteration ?: ""
            }
            val cachedScriptMap = container.quranRepository.getScriptTextsForIndices(listOf(ayah.globalIndex), script)
            val ayahArabic = cachedScriptMap[ayah.globalIndex]
                ?: ArabicDiacriticsHelper.formatForScript(ayah.textUthmani, script)
            val transId = currentTranslationId.let { if (it == "none") "en.sahih" else it }
            val translation = container.downloadRepository.fetchOrCacheTranslationForAyah(
                translationId = transId,
                surahId = ayah.surahId,
                ayahNumber = ayah.number,
                globalIndex = ayah.globalIndex
            ) ?: container.quranRepository.getTranslationText("en.sahih", ayah.globalIndex)
            val installed = container.downloadRepository.isPackInstalled(pack)
            val allTafsirs = container.catalogRepository.getTafsirs()
            val prevSheet = _uiState.value.tafsirSheet
            val isSamePackDownloading = prevSheet?.selectedPack?.id == pack.id && prevSheet.isDownloadingPack
            val prevProgress = if (isSamePackDownloading) prevSheet?.downloadProgress ?: 0 else 0

            _uiState.value = _uiState.value.copy(
                tafsirSheet = TafsirSheetState(
                    surahId = ayah.surahId,
                    ayahNumber = ayah.number,
                    ayahGlobalIndex = ayah.globalIndex,
                    surahName = surahName,
                    arabicText = ayahArabic,
                    translationText = translation,
                    selectedPack = pack,
                    availableTafsirs = allTafsirs,
                    pageAyahs = _uiState.value.pageAyahs,
                    isLoading = true,
                    errorMessage = null,
                    isOfflinePackInstalled = installed,
                    isDownloadingPack = isSamePackDownloading,
                    downloadProgress = prevProgress,
                    downloadError = null
                )
            )

            val result = container.downloadRepository.fetchOrLoadTafsirForAyah(
                pack = pack,
                surahId = ayah.surahId,
                ayahNumber = ayah.number,
                globalIndex = ayah.globalIndex
            )

            val currentSheet = _uiState.value.tafsirSheet
            if (currentSheet != null && currentSheet.ayahGlobalIndex == ayah.globalIndex && currentSheet.selectedPack.id == pack.id) {
                result.onSuccess { body ->
                    _uiState.value = _uiState.value.copy(
                        tafsirSheet = currentSheet.copy(
                            tafsirBody = body,
                            isLoading = false,
                            errorMessage = null
                        )
                    )
                }.onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        tafsirSheet = currentSheet.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Unable to load tafsir. Connect to the internet or download offline."
                        )
                    )
                }
            }
        }
    }

    fun dismissTafsir() {
        tafsirLoadJob?.cancel()
        _uiState.value = _uiState.value.copy(tafsirSheet = null)
    }

    private fun displayTextForAyah(ayah: AyahEntity): String {
        val state = _uiState.value
        val script = state.settings.arabicScript
        return state.pageScriptTexts[ayah.globalIndex]
            ?: state.companionScriptTexts[ayah.globalIndex]
            ?: ArabicDiacriticsHelper.formatForScript(ayah.textUthmani, script)
    }

    fun buildCopyTextForPageOrAyah(): String {
        val sel = _uiState.value.selectedAyah
        return if (sel != null) {
            displayTextForAyah(sel.ayah)
        } else {
            _uiState.value.pageAyahs.joinToString(" ") { "${displayTextForAyah(it)} (${it.number})" }
        }
    }

    fun buildShareTextForPageOrAyah(): String {
        val sel = _uiState.value.selectedAyah
        if (sel != null) {
            val ref = "${sel.surahName} ${sel.ayah.surahId}:${sel.ayah.number}"
            return buildString {
                append(displayTextForAyah(sel.ayah))
                if (!sel.translation.isNullOrBlank()) {
                    append("\n\n")
                    append(sel.translation)
                }
                append("\n— ")
                append(ref)
            }
        }
        val first = _uiState.value.pageAyahs.firstOrNull()
        val surahName = _uiState.value.currentSurah?.nameTransliteration ?: ""
        return buildString {
            append(_uiState.value.pageAyahs.joinToString(" ") { displayTextForAyah(it) })
            append("\n— $surahName (Page ${_uiState.value.currentPage}")
            if (first != null) append(", starting ${first.surahId}:${first.number}")
            append(")")
        }
    }

    fun buildShareContentDataForPageOrAyah(): ShareContentData {
        val raw = buildShareTextForPageOrAyah()
        val state = _uiState.value
        val displayPage = IndoPakPageCatalog.displayPageNumber(state.currentPage, state.settings.arabicScript)
        val sel = state.selectedAyah
        if (sel != null) {
            return ShareContentData(
                arabicText = displayTextForAyah(sel.ayah),
                translationText = sel.translation.orEmpty(),
                reference = "${sel.surahName} ${sel.ayah.surahId}:${sel.ayah.number}",
                pageLabel = "Page $displayPage",
                rawShareText = raw
            )
        }
        val first = state.pageAyahs.firstOrNull()
        val surahName = state.currentSurah?.nameTransliteration.orEmpty()
        val ref = buildString {
            if (surahName.isNotBlank()) append(surahName)
            if (first != null) {
                if (isNotEmpty()) append(" • ")
                append("${first.surahId}:${first.number}")
            }
        }
        return ShareContentData(
            arabicText = state.pageAyahs.take(4).joinToString(" ") { displayTextForAyah(it) },
            reference = ref,
            pageLabel = "Page $displayPage",
            rawShareText = raw
        )
    }

    class Factory(
        private val container: AppContainer,
        private val surahId: Int,
        private val ayahNumber: Int,
        private val page: Int,
        private val modeOverride: ReadingMode?,
        private val highlightLanding: Boolean = false
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ReaderViewModel(container, surahId, ayahNumber, page, modeOverride, highlightLanding) as T
    }
}

sealed interface ReaderEvent {
    data class BookmarkToggled(
        val added: Boolean,
        val isPage: Boolean,
        val page: Int,
        val surahId: Int,
        val ayah: AyahEntity?
    ) : ReaderEvent

    data object ShowTafsirMissing : ReaderEvent
    data object AudioDownloadingInProgress : ReaderEvent
}
