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
import com.example.data.quran.SurahEntity
import com.example.domain.model.TranslationPack
import com.example.domain.usecase.ArabicDiacriticsHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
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
    val tafsirBody: String = "",
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val isOfflinePackInstalled: Boolean = false,
    val isDownloadingPack: Boolean = false,
    val downloadProgress: Int = 0,
    val downloadError: String? = null
)

data class ReaderUiState(
    val currentPage: Int = 1,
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
    val selectedAyah: SelectedAyahInfo? = null,
    val showReaderSheet: Boolean = false,
    val showJumpToSurah: Boolean = false,
    val showGoToPage: Boolean = false,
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
    modeOverride: ReadingMode?
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReaderUiState())
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ReaderEvent>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    private var currentTranslationId: String = "en.sahih"
    private var currentScript: ArabicScript = ArabicScript.INDOPAK
    private var lastLoadedTextSurahId: Int = -1
    private var tafsirLoadJob: Job? = null
    private var scriptPrefetchJob: Job? = null

    init {
        viewModelScope.launch {
            if (modeOverride != null) {
                container.preferences.setReadingMode(modeOverride)
            }
            val surahs = container.quranRepository.getAllSurahs()
            val resolvedPage = when {
                initialPage in 1..604 -> initialPage
                initialSurahId in 1..114 -> {
                    val ayah = container.quranRepository.getAyahBySurahAndNumber(initialSurahId, initialAyahNumber)
                    ayah?.page ?: surahs.firstOrNull { it.id == initialSurahId }?.startPage ?: 1
                }
                else -> 1
            }
            _uiState.value = _uiState.value.copy(allSurahs = surahs)
            loadPage(resolvedPage, initialSurahId.takeIf { it in 1..114 })
        }

        viewModelScope.launch {
            container.preferences.settings.collectLatest { settings ->
                val transChanged = settings.selectedTranslationId != currentTranslationId
                val scriptChanged = settings.arabicScript != currentScript
                currentTranslationId = settings.selectedTranslationId
                currentScript = settings.arabicScript
                val tafsirPack = container.catalogRepository.getTafsir(settings.selectedTafsirId)
                    ?: container.catalogRepository.getTafsirs().firstOrNull()
                val tafsirInstalled = tafsirPack?.let { container.downloadRepository.isPackInstalled(it) } ?: false
                _uiState.value = _uiState.value.copy(
                    settings = settings,
                    isTafsirInstalled = tafsirInstalled
                )
                if (scriptChanged) {
                    refreshActivePageScriptTexts()
                }
                if (settings.readingMode == ReadingMode.TEXT &&
                    (transChanged || scriptChanged || lastLoadedTextSurahId != _uiState.value.currentSurah?.id)
                ) {
                    _uiState.value.currentSurah?.id?.let { loadTextModeSurah(it, settings.selectedTranslationId) }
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
                    if (ayah != null && ayah.page != _uiState.value.currentPage) {
                        loadPage(ayah.page)
                    }
                }
            }
        }
    }

    fun onPageSelected(page: Int) {
        if (page !in 1..604 || page == _uiState.value.currentPage) return
        viewModelScope.launch {
            loadPage(page)
        }
    }

    private suspend fun loadPage(page: Int, preferredSurahId: Int? = null) {
        val pageEntity = container.quranRepository.getPage(page)
        val ayahsOnPage = container.quranRepository.getAyahsOnPage(page)
        val boxes = container.quranRepository.getBoxesForPage(page)
        val isBookmarked = container.userRepository.isPageBookmarked(page)
        val surahs = _uiState.value.allSurahs.ifEmpty { container.quranRepository.getAllSurahs() }
        val oddRight = if (page % 2 == 1) page else (page - 1).coerceAtLeast(1)
        val evenLeft = (oddRight + 1).coerceAtMost(604)
        val companion = if (page == oddRight) evenLeft else oddRight
        val compAyahs = if (companion != page) container.quranRepository.getAyahsOnPage(companion) else emptyList()
        val compBoxes = if (companion != page) container.quranRepository.getBoxesForPage(companion) else emptyList()

        val firstAyah = ayahsOnPage.firstOrNull()
        val surahId = preferredSurahId ?: firstAyah?.surahId ?: 1
        val surah = surahs.firstOrNull { it.id == surahId } ?: surahs.firstOrNull()
        val juz = pageEntity?.juz ?: firstAyah?.juz ?: 1
        val activeScript = _uiState.value.settings.arabicScript
        val pageScripts = resolveScriptMap(ayahsOnPage, activeScript)
        val compScripts = resolveScriptMap(compAyahs, activeScript)

        _uiState.value = _uiState.value.copy(
            currentPage = page,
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

        scheduleScriptPrefetch(listOf(page, companion, (page + 1).coerceAtMost(604), (page - 1).coerceAtLeast(1)))

        if (firstAyah != null) {
            container.userRepository.saveProgress(firstAyah.globalIndex, page, firstAyah.surahId)
        }
        if (_uiState.value.settings.readingMode == ReadingMode.TEXT) {
            loadTextModeSurah(surahId, currentTranslationId)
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
        scheduleScriptPrefetch(
            listOf(
                state.currentPage,
                state.companionPage,
                (state.currentPage + 1).coerceAtMost(604),
                (state.currentPage - 1).coerceAtLeast(1)
            ).filter { it in 1..604 }
        )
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
        val ayahs = container.quranRepository.getAyahsOnPage(page)
        val map = resolveScriptMap(ayahs, script)
        return ayahs to map
    }

    fun openSurah(surahId: Int, ayahNumber: Int = 1) {
        viewModelScope.launch {
            val ayah = container.quranRepository.getAyahBySurahAndNumber(surahId, ayahNumber)
            val targetPage = ayah?.page ?: _uiState.value.allSurahs.firstOrNull { it.id == surahId }?.startPage ?: 1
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
            val trans = container.quranRepository.getTranslationText(transId, ayah.globalIndex)
            val bm = container.userRepository.isAyahBookmarked(ayah.globalIndex)
            val note = container.userRepository.getNoteForAyah(ayah.globalIndex)?.text
            val script = _uiState.value.settings.arabicScript
            val surahName = if (_uiState.value.settings.language == "ar") {
                surah?.nameArabic?.let { ArabicDiacriticsHelper.formatForScript(it, script) } ?: ""
            } else {
                surah?.nameTransliteration ?: ""
            }
            _uiState.value = _uiState.value.copy(
                selectedAyah = SelectedAyahInfo(
                    ayah = ayah,
                    surahName = surahName,
                    translation = trans,
                    isBookmarked = bm,
                    existingNote = note
                )
            )
            container.userRepository.saveProgress(ayah.globalIndex, ayah.page, ayah.surahId)
        }
    }

    fun dismissSelectedAyah() {
        _uiState.value = _uiState.value.copy(selectedAyah = null)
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
        val ayah = _uiState.value.pageAyahs.firstOrNull() ?: return
        playFromAyah(ayah, onNeedsDownload)
    }

    fun playFromAyah(ayah: AyahEntity, onNeedsDownload: (Int) -> Unit) {
        viewModelScope.launch {
            val reciterId = _uiState.value.settings.selectedReciterId
            if (container.downloadRepository.isSurahDownloading(reciterId, ayah.surahId)) {
                _events.tryEmit(ReaderEvent.AudioDownloadingInProgress)
                return@launch
            }
            val played = container.audioController.playSurah(ayah.surahId, ayah.number)
            if (!played) {
                onNeedsDownload(ayah.surahId)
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
        val ayah = targetAyah ?: _uiState.value.selectedAyah?.ayah ?: _uiState.value.pageAyahs.firstOrNull() ?: return
        val allTafsirs = container.catalogRepository.getTafsirs()
        val pack = container.catalogRepository.getTafsir(_uiState.value.settings.selectedTafsirId)
            ?: allTafsirs.firstOrNull()
        if (pack == null) {
            _events.tryEmit(ReaderEvent.ShowTafsirMissing)
            return
        }
        val surah = _uiState.value.allSurahs.firstOrNull { it.id == ayah.surahId }
        val script = _uiState.value.settings.arabicScript
        val surahName = if (_uiState.value.settings.language == "ar") {
            surah?.nameArabic?.let { ArabicDiacriticsHelper.formatForScript(it, script) } ?: ""
        } else {
            surah?.nameTransliteration ?: ""
        }
        val ayahArabic = _uiState.value.pageScriptTexts[ayah.globalIndex]
            ?: _uiState.value.companionScriptTexts[ayah.globalIndex]
            ?: ArabicDiacriticsHelper.formatForScript(ayah.textUthmani, script)
        _uiState.value = _uiState.value.copy(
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
                isLoading = true
            )
        )
        loadTafsirContent(ayah, pack)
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
            val translation = container.quranRepository.getTranslationText(transId, ayah.globalIndex)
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

    class Factory(
        private val container: AppContainer,
        private val surahId: Int,
        private val ayahNumber: Int,
        private val page: Int,
        private val modeOverride: ReadingMode?
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ReaderViewModel(container, surahId, ayahNumber, page, modeOverride) as T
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
