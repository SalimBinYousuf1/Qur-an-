package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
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

enum class SleepTimerOption(val label: String, val minutes: Int?) {
    OFF("Off", null),
    M15("15m", 15),
    M30("30m", 30),
    M45("45m", 45),
    M60("60m", 60),
    END_OF_SURAH("End of Surah", null)
}

enum class TogglePlayAction { PAUSE, REPLAY_FROM_END, PREPARE_AND_PLAY, PLAY }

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
    val speed: Float = 1.0f,
    val loopStartAyah: Int? = null,
    val loopEndAyah: Int? = null,
    val ayahRepeatTarget: Int = 1,
    val sleepTimerOption: SleepTimerOption = SleepTimerOption.OFF,
    val sleepTimerRemainingSec: Int = 0,
    val isSingleAyahMode: Boolean = false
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
    private var playerListener: Player.Listener? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var transitionActionJob: Job? = null
    private var currentAyahPlayCount: Int = 0
    private var lastTrackedAyahIdx: Int = -1
    private var playbackSessionToken: Long = 0L
    private var isHandlingCompletion: Boolean = false
    private var isProgrammaticSeek: Boolean = false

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
        playerListener?.let { old -> runCatching { controller.removeListener(old) } }
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                val ended = controller.playbackState == Player.STATE_ENDED
                val effectivePlaying = isPlaying && !ended
                _state.value = _state.value.copy(isPlaying = effectivePlaying)
                if (effectivePlaying) {
                    startProgressLoop()
                } else {
                    progressJob?.cancel()
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                // Ignore re-entrant callbacks caused by our own loop/repeat seeks
                if (isProgrammaticSeek) {
                    isProgrammaticSeek = false
                    return
                }
                val idx = controller.currentMediaItemIndex
                updateCurrentAyahIndex(idx, reason)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_ENDED -> {
                        progressJob?.cancel()
                        if (_state.value.isActive && !isHandlingCompletion) {
                            val token = playbackSessionToken
                            scope.launch { handleSurahCompleted(token) }
                        }
                    }
                    Player.STATE_IDLE -> {
                        progressJob?.cancel()
                        if (_state.value.isPlaying) {
                            _state.value = _state.value.copy(isPlaying = false)
                        }
                    }
                    Player.STATE_READY -> {
                        isHandlingCompletion = false
                    }
                    else -> Unit
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                progressJob?.cancel()
                transitionActionJob?.cancel()
                isHandlingCompletion = false
                isProgrammaticSeek = false
                runCatching {
                    controller.playWhenReady = false
                    controller.pause()
                }
                _state.value = _state.value.copy(isPlaying = false)
                _messages.tryEmit(
                    if (_state.value.isSingleAyahMode) {
                        "Could not play this ayah. Check your connection and try again."
                    } else {
                        "Audio could not play cleanly. Please re-download this surah."
                    }
                )
            }
        }
        playerListener = listener
        controller.addListener(listener)
    }

    private fun scheduleLoopSeek(targetIdx: Int, delayMs: Long = 100L) {
        val token = playbackSessionToken
        transitionActionJob?.cancel()
        transitionActionJob = scope.launch {
            if (delayMs > 0L) delay(delayMs)
            val c = mediaController ?: return@launch
            if (token != playbackSessionToken || !_state.value.isActive || !c.isConnected) return@launch
            if (targetIdx !in 0 until c.mediaItemCount) return@launch
            isProgrammaticSeek = true
            c.seekTo(targetIdx, 0L)
            if (c.playbackState == Player.STATE_IDLE) {
                c.prepare()
            }
            c.play()
        }
    }

    private fun updateCurrentAyahIndex(index: Int, reason: Int) {
        if (index < 0 || index >= currentSurahAyahGlobals.size) return
        val st = _state.value
        val ayahNum = currentSurahAyahNumbers.getOrElse(index) { index + 1 }
        val isAutoAdvance = reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO

        // Only apply automatic repeat / A-B loop intercepts when ExoPlayer naturally finished an ayah.
        // Never intercept manual Next/Previous/Seek taps!
        if (isAutoAdvance) {
            if (st.repeatMode == AudioRepeatMode.AYAH && lastTrackedAyahIdx in currentSurahAyahGlobals.indices) {
                scheduleLoopSeek(lastTrackedAyahIdx, delayMs = 0L)
                return
            }

            val loopStart = st.loopStartAyah
            val loopEnd = st.loopEndAyah
            if (loopStart != null && loopEnd != null && loopEnd >= loopStart && ayahNum > loopEnd) {
                val targetIdx = currentSurahAyahNumbers.indexOf(loopStart)
                if (targetIdx >= 0) {
                    scheduleLoopSeek(targetIdx, delayMs = 0L)
                    return
                }
            }

            if (st.ayahRepeatTarget > 1 &&
                lastTrackedAyahIdx in currentSurahAyahGlobals.indices &&
                index != lastTrackedAyahIdx
            ) {
                if (currentAyahPlayCount + 1 < st.ayahRepeatTarget) {
                    currentAyahPlayCount++
                    scheduleLoopSeek(lastTrackedAyahIdx, delayMs = 0L)
                    return
                } else {
                    currentAyahPlayCount = 0
                }
            }
        } else {
            // User manually jumped to a different ayah: reset per-ayah repeat counter cleanly
            currentAyahPlayCount = 0
        }

        lastTrackedAyahIdx = index
        val globalIdx = currentSurahAyahGlobals[index]
        val text = currentSurahAyahTexts.getOrElse(index) { "" }
        val page = currentSurahPages.getOrElse(index) { 1 }

        _state.value = st.copy(
            currentAyahNumber = ayahNum,
            currentAyahGlobalIndex = globalIdx,
            currentAyahText = text
        )
        scope.launch {
            userRepo.saveProgress(globalIdx, page, _state.value.surahId)
        }
    }

    private fun stopAtEndCleanly(message: String? = null) {
        progressJob?.cancel()
        transitionActionJob?.cancel()
        val c = mediaController
        if (c != null && c.isConnected) {
            // Explicitly clear playWhenReady & pause so ExoPlayer does NOT loop or toggle play/pause at EOF
            c.playWhenReady = false
            c.pause()
        }
        _state.value = _state.value.copy(
            isPlaying = false,
            currentPositionMs = _state.value.durationMs
        )
        if (message != null) {
            _messages.tryEmit(message)
        }
    }

    private suspend fun handleSurahCompleted(token: Long) {
        if (token != playbackSessionToken || isHandlingCompletion) return
        isHandlingCompletion = true
        try {
            val current = _state.value
            if (current.sleepTimerOption == SleepTimerOption.END_OF_SURAH) {
                clearSleepTimer()
                stopAtEndCleanly("Sleep timer finished at end of Surah.")
                return
            }
            // Handle Repeat Ayah cleanly for the final ayah of the Surah (avoiding native REPEAT_MODE_ONE MP3 glitch)
            if (current.repeatMode == AudioRepeatMode.AYAH && currentSurahAyahGlobals.isNotEmpty()) {
                val targetIdx = lastTrackedAyahIdx.coerceIn(0, currentSurahAyahGlobals.lastIndex)
                isHandlingCompletion = false
                scheduleLoopSeek(targetIdx, delayMs = 80L)
                return
            }
            // Handle finite Ayah repeat (2x, 3x, 5x) on the final ayah of the Surah
            if (current.ayahRepeatTarget > 1 && lastTrackedAyahIdx in currentSurahAyahGlobals.indices) {
                if (currentAyahPlayCount + 1 < current.ayahRepeatTarget) {
                    currentAyahPlayCount++
                    val targetIdx = lastTrackedAyahIdx
                    isHandlingCompletion = false
                    scheduleLoopSeek(targetIdx, delayMs = 80L)
                    return
                } else {
                    currentAyahPlayCount = 0
                }
            }
            if (current.loopStartAyah != null && current.loopEndAyah != null) {
                val targetIdx = currentSurahAyahNumbers.indexOf(current.loopStartAyah)
                if (targetIdx >= 0) {
                    isHandlingCompletion = false
                    scheduleLoopSeek(targetIdx, delayMs = 80L)
                    return
                }
            }
            if (current.isSingleAyahMode) {
                stopAtEndCleanly()
                return
            }
            if (current.repeatMode == AudioRepeatMode.SURAH) {
                isHandlingCompletion = false
                scheduleLoopSeek(0, delayMs = 80L)
                return
            }
            val autoPlay = prefs.settings.first().autoPlay
            if (autoPlay && current.surahId < 114) {
                val nextSurah = current.surahId + 1
                if (downloadRepo.isSurahDownloaded(current.reciterId, nextSurah)) {
                    isHandlingCompletion = false
                    playSurah(nextSurah, 1, current.reciterId)
                } else {
                    stopAtEndCleanly("Next surah is not downloaded.")
                }
            } else {
                stopAtEndCleanly()
            }
        } finally {
            isHandlingCompletion = false
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                val c = mediaController
                if (c != null && c.isConnected && c.playbackState != Player.STATE_ENDED) {
                    val dur = c.duration.let { if (it > 0L) it else 0L }
                    val pos = c.currentPosition.coerceAtLeast(0L).let { if (dur > 0L) it.coerceAtMost(dur) else it }
                    _state.value = _state.value.copy(
                        currentPositionMs = pos,
                        durationMs = dur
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
            !f.exists() || f.length() < NarrationAudioPlayer.MIN_VALID_AUDIO_BYTES
        }
        if (missingOrEmpty) {
            _messages.tryEmit("Surah audio is incomplete. Please re-download.")
            return false
        }
        val reciter = catalogRepo.getReciter(reciterId)

        // Reset session counters so stale indices or loop markers never cause infinite seek loops
        transitionActionJob?.cancel()
        progressJob?.cancel()
        val token = ++playbackSessionToken
        isHandlingCompletion = false
        isProgrammaticSeek = false
        currentAyahPlayCount = 0

        val keepLoop = _state.value.surahId == surahId &&
            _state.value.loopStartAyah != null &&
            _state.value.loopEndAyah != null &&
            (_state.value.loopEndAyah ?: 0) <= ayahs.size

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
        lastTrackedAyahIdx = startIdx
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
            currentPositionMs = 0L,
            durationMs = 0L,
            speed = speed,
            loopStartAyah = if (keepLoop) _state.value.loopStartAyah else null,
            loopEndAyah = if (keepLoop) _state.value.loopEndAyah else null,
            isSingleAyahMode = false
        )

        ensureController { controller ->
            if (token != playbackSessionToken) return@ensureController
            // Keep ExoPlayer repeatMode OFF for single-ayah & Surah repeats so our controller
            // performs clean, glitch-free seeks outside native decoder gapless looping.
            controller.repeatMode = Player.REPEAT_MODE_OFF
            isProgrammaticSeek = true
            controller.setMediaItems(items, startIdx, 0L)
            controller.setPlaybackSpeed(speed)
            controller.prepare()
            controller.play()
        }
        return true
    }

    /**
     * Plays a single ayah immediately without requiring the full Surah to be downloaded.
     * Uses the local cached MP3 if present; otherwise streams that single ayah's URL right away
     * and caches only that single ayah MP3 in the background for offline replay.
     */
    suspend fun playSingleAyah(
        surahId: Int,
        ayahNumber: Int,
        reciterIdOverride: String? = null
    ): Result<Unit> {
        val settings = prefs.settings.first()
        val reciterId = reciterIdOverride ?: settings.selectedReciterId
        val reciter = catalogRepo.getReciter(reciterId)
        val surah = quranRepo.getSurah(surahId)
            ?: return Result.failure(IllegalStateException("Surah not found."))
        val ayah = quranRepo.getAyahBySurahAndNumber(surahId, ayahNumber)
            ?: return Result.failure(IllegalStateException("Ayah not found."))

        val localFile = downloadRepo.audioAyahFile(reciterId, surahId, ayahNumber)
        val hasValidLocal = localFile.exists() && localFile.length() >= NarrationAudioPlayer.MIN_VALID_AUDIO_BYTES
        val uri: Uri = if (hasValidLocal) {
            Uri.fromFile(localFile)
        } else {
            when (downloadRepo.checkNetworkPermission()) {
                com.example.data.download.NetworkCheckResult.OFFLINE ->
                    return Result.failure(IllegalStateException("Connect to the internet to play this ayah."))
                com.example.data.download.NetworkCheckResult.WIFI_REQUIRED ->
                    return Result.failure(IllegalStateException("Connect to Wi-Fi or allow mobile data in Settings."))
                com.example.data.download.NetworkCheckResult.OK -> Unit
            }
            Uri.parse(reciter.ayahAudioUrl(surahId, ayahNumber))
        }

        // Toggle pause/stop if the same single ayah is already playing
        val cur = _state.value
        if (cur.isActive && cur.isSingleAyahMode &&
            cur.surahId == surahId && cur.currentAyahNumber == ayahNumber &&
            cur.reciterId == reciterId && cur.isPlaying
        ) {
            pause()
            return Result.success(Unit)
        }

        transitionActionJob?.cancel()
        progressJob?.cancel()
        val token = ++playbackSessionToken
        isHandlingCompletion = false
        isProgrammaticSeek = false
        currentAyahPlayCount = 0

        currentSurahAyahGlobals = listOf(ayah.globalIndex)
        currentSurahAyahNumbers = listOf(ayah.number)
        currentSurahAyahTexts = listOf(ayah.textUthmani)
        currentSurahPages = listOf(ayah.page)
        lastTrackedAyahIdx = 0

        val item = MediaItem.Builder()
            .setUri(uri)
            .setMediaId("single:${surahId}:${ayah.number}")
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle("${surah.nameTransliteration} • Ayah ${ayah.number}")
                    .setArtist(reciter.nameEnglish)
                    .build()
            )
            .build()

        val speed = settings.playbackSpeed
        _state.value = _state.value.copy(
            isActive = true,
            isPlaying = true,
            reciterId = reciter.id,
            reciterName = reciter.displayName(settings.language == "ar"),
            surahId = surah.id,
            surahName = if (settings.language == "ar") ArabicDiacriticsHelper.formatForScript(surah.nameArabic, settings.arabicScript) else surah.nameTransliteration,
            currentAyahNumber = ayah.number,
            currentAyahGlobalIndex = ayah.globalIndex,
            currentAyahText = ayah.textUthmani,
            totalAyahsInSurah = surah.ayahCount,
            currentPositionMs = 0L,
            durationMs = 0L,
            speed = speed,
            loopStartAyah = null,
            loopEndAyah = null,
            isSingleAyahMode = true
        )

        ensureController { controller ->
            if (token != playbackSessionToken) return@ensureController
            controller.repeatMode = Player.REPEAT_MODE_OFF
            isProgrammaticSeek = true
            controller.setMediaItems(listOf(item), 0, 0L)
            controller.setPlaybackSpeed(speed)
            controller.prepare()
            controller.play()
        }

        // Cache only this single ayah silently in the background so future plays work offline
        if (!hasValidLocal) {
            scope.launch(Dispatchers.IO) {
                runCatching { downloadRepo.downloadSingleAyahAudio(reciter, surahId, ayahNumber) }
            }
        }
        return Result.success(Unit)
    }

    fun pause() {
        transitionActionJob?.cancel()
        val c = mediaController ?: return
        if (c.isConnected) {
            c.playWhenReady = false
            c.pause()
        }
        _state.value = _state.value.copy(isPlaying = false)
    }

    fun togglePlayPause() {
        val c = mediaController ?: return
        if (!c.isConnected) return
        val action = resolveToggleAction(
            isPlaying = c.isPlaying,
            playWhenReady = c.playWhenReady,
            playbackState = c.playbackState
        )
        when (action) {
            TogglePlayAction.PAUSE -> {
                transitionActionJob?.cancel()
                c.playWhenReady = false
                c.pause()
            }
            TogglePlayAction.REPLAY_FROM_END -> {
                isHandlingCompletion = false
                currentAyahPlayCount = 0
                val safeIdx = c.currentMediaItemIndex.takeIf { it in 0 until c.mediaItemCount } ?: 0
                lastTrackedAyahIdx = safeIdx
                isProgrammaticSeek = true
                c.seekTo(safeIdx, 0L)
                c.play()
            }
            TogglePlayAction.PREPARE_AND_PLAY -> {
                isHandlingCompletion = false
                c.prepare()
                c.play()
            }
            TogglePlayAction.PLAY -> {
                isHandlingCompletion = false
                c.play()
            }
        }
    }

    fun nextAyah() {
        transitionActionJob?.cancel()
        currentAyahPlayCount = 0
        val c = mediaController ?: return
        if (c.hasNextMediaItem()) {
            c.seekToNextMediaItem()
        }
    }

    fun previousAyah() {
        transitionActionJob?.cancel()
        currentAyahPlayCount = 0
        val c = mediaController ?: return
        if (c.hasPreviousMediaItem()) {
            c.seekToPreviousMediaItem()
        } else {
            c.seekTo(0L)
        }
    }

    fun seekToAyahIndex(ayahIndex0: Int) {
        transitionActionJob?.cancel()
        currentAyahPlayCount = 0
        val c = mediaController ?: return
        if (ayahIndex0 in 0 until c.mediaItemCount) {
            c.seekTo(ayahIndex0, 0L)
        }
    }

    fun seekToPosition(posMs: Long) {
        transitionActionJob?.cancel()
        val c = mediaController ?: return
        val dur = c.duration
        val safePos = if (dur > 0L) posMs.coerceIn(0L, dur) else posMs.coerceAtLeast(0L)
        c.seekTo(safePos)
    }

    fun cycleRepeatMode() {
        transitionActionJob?.cancel()
        val next = when (_state.value.repeatMode) {
            AudioRepeatMode.OFF -> AudioRepeatMode.AYAH
            AudioRepeatMode.AYAH -> AudioRepeatMode.SURAH
            AudioRepeatMode.SURAH -> AudioRepeatMode.OFF
        }
        currentAyahPlayCount = 0
        _state.value = _state.value.copy(repeatMode = next)
        // Always keep native ExoPlayer repeatMode OFF so we never trigger MP3 decoder EOF crackle
        mediaController?.repeatMode = Player.REPEAT_MODE_OFF
    }

    fun cycleSpeed() {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        val cur = _state.value.speed
        val next = speeds[(speeds.indexOfFirst { kotlin.math.abs(it - cur) < 0.05f } + 1) % speeds.size]
        setSpeed(next)
    }

    fun cycleAyahRepeatCount() {
        val targets = listOf(1, 2, 3, 5)
        val cur = _state.value.ayahRepeatTarget
        val next = targets[(targets.indexOf(cur) + 1) % targets.size]
        currentAyahPlayCount = 0
        _state.value = _state.value.copy(ayahRepeatTarget = next)
    }

    fun toggleABLoopMarker() {
        val st = _state.value
        val ayah = st.currentAyahNumber
        val start = st.loopStartAyah
        val end = st.loopEndAyah
        when {
            start == null -> {
                _state.value = st.copy(loopStartAyah = ayah, loopEndAyah = null)
                _messages.tryEmit("Loop start set at Ayah $ayah")
            }
            end == null -> {
                val lo = minOf(start, ayah)
                val hi = maxOf(start, ayah)
                _state.value = st.copy(loopStartAyah = lo, loopEndAyah = hi)
                _messages.tryEmit("Looping Ayah $lo to $hi")
            }
            else -> {
                _state.value = st.copy(loopStartAyah = null, loopEndAyah = null)
                _messages.tryEmit("A-B loop cleared")
            }
        }
    }

    fun setSleepTimer(option: SleepTimerOption) {
        sleepTimerJob?.cancel()
        val minutes = option.minutes
        if (option == SleepTimerOption.OFF) {
            _state.value = _state.value.copy(sleepTimerOption = SleepTimerOption.OFF, sleepTimerRemainingSec = 0)
            return
        }
        if (option == SleepTimerOption.END_OF_SURAH) {
            _state.value = _state.value.copy(sleepTimerOption = option, sleepTimerRemainingSec = 0)
            _messages.tryEmit("Will pause at end of Surah")
            return
        }
        val totalSec = (minutes ?: 0) * 60
        _state.value = _state.value.copy(sleepTimerOption = option, sleepTimerRemainingSec = totalSec)
        sleepTimerJob = scope.launch {
            var remaining = totalSec
            while (remaining > 0) {
                delay(1000L)
                remaining--
                _state.value = _state.value.copy(sleepTimerRemainingSec = remaining)
            }
            stopAtEndCleanly("Sleep timer paused playback.")
        }
    }

    fun clearSleepTimer() {
        sleepTimerJob?.cancel()
        _state.value = _state.value.copy(sleepTimerOption = SleepTimerOption.OFF, sleepTimerRemainingSec = 0)
    }

    fun setSpeed(speed: Float) {
        _state.value = _state.value.copy(speed = speed)
        mediaController?.setPlaybackSpeed(speed)
        scope.launch { prefs.setPlaybackSpeed(speed) }
    }

    fun stop() {
        playbackSessionToken++
        isHandlingCompletion = false
        isProgrammaticSeek = false
        progressJob?.cancel()
        transitionActionJob?.cancel()
        sleepTimerJob?.cancel()
        currentAyahPlayCount = 0
        lastTrackedAyahIdx = -1
        mediaController?.let { c ->
            runCatching {
                c.playWhenReady = false
                c.stop()
                c.clearMediaItems()
            }
        }
        _state.value = AudioPlaybackState(
            speed = _state.value.speed,
            repeatMode = _state.value.repeatMode
        )
    }

    companion object {
        internal fun resolveToggleAction(
            isPlaying: Boolean,
            playWhenReady: Boolean,
            playbackState: Int
        ): TogglePlayAction = when {
            playbackState == Player.STATE_ENDED -> TogglePlayAction.REPLAY_FROM_END
            playbackState == Player.STATE_IDLE -> TogglePlayAction.PREPARE_AND_PLAY
            isPlaying || (playWhenReady && playbackState == Player.STATE_BUFFERING) -> TogglePlayAction.PAUSE
            else -> TogglePlayAction.PLAY
        }
    }
}
