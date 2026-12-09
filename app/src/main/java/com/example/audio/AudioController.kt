package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.download.DownloadRepository
import com.example.data.prefs.AppPreferences
import com.example.data.quran.CatalogRepository
import com.example.data.quran.QuranRepository
import com.example.data.user.UserRepository
import com.example.domain.usecase.ArabicDiacriticsHelper
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class AudioRepeatMode { OFF, AYAH, SURAH }

data class AudioPlaybackState(
    val isActive: Boolean = false,
    val isPlaying: Boolean = false,
    val reciterId: String = "alafasy",
    val reciterName: String = "Mishary Rashid Alafasy",
    val surahId: Int = 1,
    val surahName: String = "Al-Fatiha",
    val currentAyahNumber: Int = 1,
    val currentAyahGlobalIndex: Int = 1,
    val currentAyahText: String = "",
    val totalAyahsInSurah: Int = 7,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val repeatMode: AudioRepeatMode = AudioRepeatMode.OFF,
    val speed: Float = 1.0f
)

class AudioController(
    private val context: Context,
    private val quranRepo: QuranRepository,
    private val userRepo: UserRepository,
    private val downloadRepo: DownloadRepository,
    private val catalogRepo: CatalogRepository,
    private val prefs: AppPreferences
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    private var currentSurahAyahGlobals: List<Int> = emptyList()
    private var currentSurahAyahNumbers: List<Int> = emptyList()
    private var currentSurahAyahTexts: List<String> = emptyList()
    private var currentSurahPages: List<Int> = emptyList()

    private fun ensureController(onReady: (MediaController) -> Unit) {
        val existing = mediaController
        if (existing != null && existing.isConnected) {
            onReady(existing)
            return
        }
        runCatching {
            val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
            val future = MediaController.Builder(context, token).buildAsync()
            controllerFuture = future
            future.addListener(
                {
                    runCatching { future.get() }.onSuccess { controller ->
                        mediaController = controller
                        attachListener(controller)
                        onReady(controller)
                    }
                },
                ContextCompat.getMainExecutor(context)
            )
        }
    }

    private fun attachListener(controller: MediaController) {
        controller.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.value = _state.value.copy(isPlaying = isPlaying)
                if (isPlaying) startProgressLoop() else progressJob?.cancel()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val idx = controller.currentMediaItemIndex
                updateCurrentAyahIndex(idx)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && _state.value.isActive) {
                    scope.launch { handleSurahCompleted() }
                }
            }
        })
    }

    private fun updateCurrentAyahIndex(index: Int) {
        if (index < 0 || index >= currentSurahAyahGlobals.size) return
        val globalIdx = currentSurahAyahGlobals[index]
        val text = currentSurahAyahTexts.getOrElse(index) { "" }
        val page = currentSurahPages.getOrElse(index) { 1 }
        val ayahNum = currentSurahAyahNumbers.getOrElse(index) { index + 1 }
        _state.value = _state.value.copy(
            currentAyahNumber = ayahNum,
            currentAyahGlobalIndex = globalIdx,
            currentAyahText = text
        )
        scope.launch {
            userRepo.saveProgress(globalIdx, page, _state.value.surahId)
        }
    }

    private suspend fun handleSurahCompleted() {
        val current = _state.value
        if (current.repeatMode == AudioRepeatMode.SURAH) {
            playSurah(current.surahId, 1, current.reciterId)
            return
        }
        val autoPlay = prefs.settings.first().autoPlay
        if (autoPlay && current.surahId < 114) {
            val nextSurah = current.surahId + 1
            if (downloadRepo.isSurahDownloaded(current.reciterId, nextSurah)) {
                playSurah(nextSurah, 1, current.reciterId)
            } else {
                _state.value = _state.value.copy(isPlaying = false)
                _messages.tryEmit("Next surah is not downloaded.")
            }
        } else {
            _state.value = _state.value.copy(isPlaying = false)
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                val c = mediaController
                if (c != null && c.isConnected) {
                    _state.value = _state.value.copy(
                        currentPositionMs = c.currentPosition.coerceAtLeast(0L),
                        durationMs = c.duration.coerceAtLeast(0L)
                    )
                }
                delay(400L)
            }
        }
    }

    suspend fun playSurah(surahId: Int, startAyahNumber: Int = 1, reciterIdOverride: String? = null): Boolean {
        val settings = prefs.settings.first()
        val reciterId = reciterIdOverride ?: settings.selectedReciterId
        if (!downloadRepo.isSurahDownloaded(reciterId, surahId)) {
            return false
        }
        val surah = quranRepo.getSurah(surahId) ?: return false
        val ayahs = quranRepo.getAyahsInSurah(surahId)
        if (ayahs.isEmpty()) return false
        val missingOrEmpty = ayahs.any { ayah ->
            val f = downloadRepo.audioAyahFile(reciterId, surahId, ayah.number)
            !f.exists() || f.length() <= 0L
        }
        if (missingOrEmpty) {
            _messages.tryEmit("Surah audio is incomplete. Please re-download.")
            return false
        }
        val reciter = catalogRepo.getReciter(reciterId)

        currentSurahAyahGlobals = ayahs.map { it.globalIndex }
        currentSurahAyahNumbers = ayahs.map { it.number }
        currentSurahAyahTexts = ayahs.map { it.textUthmani }
        currentSurahPages = ayahs.map { it.page }

        val items = ayahs.map { ayah ->
            val file = downloadRepo.audioAyahFile(reciterId, surahId, ayah.number)
            MediaItem.Builder()
                .setUri(Uri.fromFile(file))
                .setMediaId("${surahId}:${ayah.number}")
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle("${surah.nameTransliteration} • Ayah ${ayah.number}")
                        .setArtist(reciter.nameEnglish)
                        .build()
                )
                .build()
        }

        val startIdx = ayahs.indexOfFirst { it.number == startAyahNumber }.let { found ->
            if (found >= 0) found else (startAyahNumber - 1).coerceIn(0, items.lastIndex.coerceAtLeast(0))
        }
        val speed = settings.playbackSpeed

        _state.value = _state.value.copy(
            isActive = true,
            isPlaying = true,
            reciterId = reciter.id,
            reciterName = reciter.displayName(settings.language == "ar"),
            surahId = surah.id,
            surahName = if (settings.language == "ar") ArabicDiacriticsHelper.formatForScript(surah.nameArabic, settings.arabicScript) else surah.nameTransliteration,
            currentAyahNumber = currentSurahAyahNumbers.getOrElse(startIdx) { startIdx + 1 },
            currentAyahGlobalIndex = currentSurahAyahGlobals.getOrElse(startIdx) { 1 },
            currentAyahText = currentSurahAyahTexts.getOrElse(startIdx) { "" },
            totalAyahsInSurah = ayahs.size,
            speed = speed
        )

        ensureController { controller ->
            controller.setMediaItems(items, startIdx, 0L)
            controller.setPlaybackSpeed(speed)
            controller.repeatMode = when (_state.value.repeatMode) {
                AudioRepeatMode.OFF -> Player.REPEAT_MODE_OFF
                AudioRepeatMode.AYAH -> Player.REPEAT_MODE_ONE
                AudioRepeatMode.SURAH -> Player.REPEAT_MODE_ALL
            }
            controller.prepare()
            controller.play()
        }
        return true
    }

    fun togglePlayPause() {
        val c = mediaController ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

    fun nextAyah() {
        val c = mediaController ?: return
        if (c.hasNextMediaItem()) {
            c.seekToNextMediaItem()
        }
    }

    fun previousAyah() {
        val c = mediaController ?: return
        if (c.hasPreviousMediaItem()) {
            c.seekToPreviousMediaItem()
        } else {
            c.seekTo(0L)
        }
    }

    fun seekToAyahIndex(ayahIndex0: Int) {
        val c = mediaController ?: return
        if (ayahIndex0 in 0 until c.mediaItemCount) {
            c.seekTo(ayahIndex0, 0L)
        }
    }

    fun seekToPosition(posMs: Long) {
        mediaController?.seekTo(posMs)
    }

    fun cycleRepeatMode() {
        val next = when (_state.value.repeatMode) {
            AudioRepeatMode.OFF -> AudioRepeatMode.AYAH
            AudioRepeatMode.AYAH -> AudioRepeatMode.SURAH
            AudioRepeatMode.SURAH -> AudioRepeatMode.OFF
        }
        _state.value = _state.value.copy(repeatMode = next)
        mediaController?.repeatMode = when (next) {
            AudioRepeatMode.OFF -> Player.REPEAT_MODE_OFF
            AudioRepeatMode.AYAH -> Player.REPEAT_MODE_ONE
            AudioRepeatMode.SURAH -> Player.REPEAT_MODE_ALL
        }
    }

    fun cycleSpeed() {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
        val cur = _state.value.speed
        val next = speeds[(speeds.indexOfFirst { kotlin.math.abs(it - cur) < 0.05f } + 1) % speeds.size]
        setSpeed(next)
    }

    fun setSpeed(speed: Float) {
        _state.value = _state.value.copy(speed = speed)
        mediaController?.setPlaybackSpeed(speed)
        scope.launch { prefs.setPlaybackSpeed(speed) }
    }

    fun stop() {
        progressJob?.cancel()
        mediaController?.stop()
        mediaController?.clearMediaItems()
        _state.value = AudioPlaybackState(
            speed = _state.value.speed,
            repeatMode = _state.value.repeatMode
        )
    }
}
