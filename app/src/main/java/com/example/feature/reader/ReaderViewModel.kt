package com.example.feature.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.prefs.ReadingMode
import com.example.data.prefs.UserSettings
import com.example.data.quran.AyahBoxEntity
import com.example.data.quran.AyahEntity
import com.example.data.quran.AyahWithTranslation
import com.example.data.quran.SurahEntity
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

data class ReaderUiState(
    val currentPage: Int = 1,
    val currentJuz: Int = 1,
    val currentSurah: SurahEntity? = null,
    val allSurahs: List<SurahEntity> = emptyList(),
    val pageAyahs: List<AyahEntity> = emptyList(),
    val pageBoxes: List<AyahBoxEntity> = emptyList(),
    val textModeAyahs: List<AyahWithTranslation> = emptyList(),
    val isPageBookmarked: Boolean = false,
    val barsVisible: Boolean = true,
    val selectedAyah: SelectedAyahInfo? = null,
    val showReaderSheet: Boolean = false,
    val showJumpToSurah: Boolean = false,
    val showGoToPage: Boolean = false,
    val editingNoteAyah: SelectedAyahInfo? = null,
    val tafsirContent: Pair<String, String>? = null, // title to body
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
    private var lastLoadedTextSurahId: Int = -1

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
                currentTranslationId = settings.selectedTranslationId
                val tafsirPack = container.catalogRepository.getTafsirs().firstOrNull()
                val tafsirInstalled = tafsirPack?.let { container.downloadRepository.isPackInstalled(it) } ?: false
                _uiState.value = _uiState.value.copy(
                    settings = settings,
                    isTafsirInstalled = tafsirInstalled
                )
                if (settings.readingMode == ReadingMode.TEXT && (transChanged || lastLoadedTextSurahId != _uiState.value.currentSurah?.id)) {
                    _uiState.value.currentSurah?.id?.let { loadTextModeSurah(it, settings.selectedTranslationId) }
                }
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

        val firstAyah = ayahsOnPage.firstOrNull()
        val surahId = preferredSurahId ?: firstAyah?.surahId ?: 1
        val surah = surahs.firstOrNull { it.id == surahId } ?: surahs.firstOrNull()
        val juz = pageEntity?.juz ?: firstAyah?.juz ?: 1

        _uiState.value = _uiState.value.copy(
            currentPage = page,
            currentJuz = juz,
            currentSurah = surah,
            allSurahs = surahs,
            pageAyahs = ayahsOnPage,
            pageBoxes = boxes,
            isPageBookmarked = isBookmarked
        )

        if (firstAyah != null) {
            container.userRepository.saveProgress(firstAyah.globalIndex, page, firstAyah.surahId)
        }
        if (_uiState.value.settings.readingMode == ReadingMode.TEXT) {
            loadTextModeSurah(surahId, currentTranslationId)
        }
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
        _uiState.value = _uiState.value.copy(textModeAyahs = list)
    }

    fun toggleBars() {
        _uiState.value = _uiState.value.copy(barsVisible = !_uiState.value.barsVisible)
    }

    fun selectAyahByTap(normX: Float, normY: Float): Boolean {
        val hit = _uiState.value.pageBoxes.firstOrNull { b ->
            normX >= (b.x - 0.015f) && normX <= (b.x + b.width + 0.015f) &&
                normY >= (b.y - 0.01f) && normY <= (b.y + b.height + 0.01f)
        } ?: return false
        val ayah = _uiState.value.pageAyahs.firstOrNull { it.globalIndex == hit.ayahGlobalIndex } ?: return false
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
            val surahName = if (_uiState.value.settings.language == "ar") {
                surah?.nameArabic ?: ""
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

    fun openTafsir() {
        viewModelScope.launch {
            val tafsirPack = container.catalogRepository.getTafsirs().firstOrNull()
            val installed = tafsirPack?.let { container.downloadRepository.isPackInstalled(it) } ?: false
            if (!installed || tafsirPack == null) {
                _events.tryEmit(ReaderEvent.ShowTafsirMissing)
                return@launch
            }
            val ayah = _uiState.value.selectedAyah?.ayah ?: _uiState.value.pageAyahs.firstOrNull() ?: return@launch
            val text = container.quranRepository.getTranslationText(tafsirPack.id, ayah.globalIndex)
            val surahName = _uiState.value.currentSurah?.nameTransliteration ?: ""
            _uiState.value = _uiState.value.copy(
                showReaderSheet = false,
                tafsirContent = "$surahName ${ayah.surahId}:${ayah.number} • ${tafsirPack.name}" to (text ?: "")
            )
        }
    }

    fun dismissTafsir() {
        _uiState.value = _uiState.value.copy(tafsirContent = null)
    }

    fun buildCopyTextForPageOrAyah(): String {
        val sel = _uiState.value.selectedAyah
        return if (sel != null) {
            sel.ayah.textUthmani
        } else {
            _uiState.value.pageAyahs.joinToString(" ") { "${it.textUthmani} (${it.number})" }
        }
    }

    fun buildShareTextForPageOrAyah(): String {
        val sel = _uiState.value.selectedAyah
        if (sel != null) {
            val ref = "${sel.surahName} ${sel.ayah.surahId}:${sel.ayah.number}"
            return buildString {
                append(sel.ayah.textUthmani)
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
            append(_uiState.value.pageAyahs.joinToString(" ") { it.textUthmani })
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
}
