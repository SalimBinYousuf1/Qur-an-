package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.Locale

data class NarrationState(
    val activeKey: String? = null,
    val isLoading: Boolean = false,
    val isPlaying: Boolean = false,
    val error: String? = null
)

/**
 * Lightweight audio engine dedicated to:
 * 1) Real MP3 playback of verse-by-verse Quran translations (Urdu: Shamshad Ali Khan, English: Ibrahim Walk)
 *    and single-ayah recitations (local cached file or HTTPS stream).
 * 2) On-device Text-to-Speech narration of Tafsir commentaries (English, Arabic, Urdu), automatically
 *    chunking long commentaries so playback never truncates.
 *
 * Uses strict generation tokens, deferred MediaPlayer release outside native callbacks,
 * explicit AudioFocus management, and corrupt-file detection to avoid end-of-ayah glitching
 * or play/pause loops.
 */
class NarrationAudioPlayer(private val context: Context) {

    private val _state = MutableStateFlow(NarrationState())
    val state: StateFlow<NarrationState> = _state.asStateFlow()

    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var mediaPlayer: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingTtsAction: (() -> Unit)? = null
    private var playbackToken: Long = 0L

    private fun requestFocus(): Boolean {
        val am = audioManager ?: return true
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setOnAudioFocusChangeListener { change ->
                    if (change == AudioManager.AUDIOFOCUS_LOSS ||
                        change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                    ) {
                        mainHandler.post { stop() }
                    }
                }
                .build()
                .also { focusRequest = it }
            am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT) ==
                AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun abandonFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { runCatching { am.abandonAudioFocusRequest(it) } }
        } else {
            @Suppress("DEPRECATION")
            runCatching { am.abandonAudioFocus(null) }
        }
    }

    fun playAudioSource(
        key: String,
        localFile: File? = null,
        streamUrl: String? = null
    ) {
        if (_state.value.activeKey == key && (_state.value.isPlaying || _state.value.isLoading)) {
            stop()
            return
        }
        stop()
        val token = ++playbackToken

        val validLocal = localFile?.takeIf { isValidLocalAudioFile(it) }
        val hasLocal = validLocal != null
        if (!hasLocal && streamUrl.isNullOrBlank()) {
            _state.value = NarrationState(activeKey = key, error = "Audio not available.")
            return
        }

        requestFocus()
        _state.value = NarrationState(activeKey = key, isLoading = true, isPlaying = false, error = null)

        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                isLooping = false
                if (hasLocal) {
                    setDataSource(validLocal!!.absolutePath)
                } else {
                    setDataSource(streamUrl!!)
                }
                setOnPreparedListener { player ->
                    if (playbackToken == token && mediaPlayer === player) {
                        runCatching {
                            player.isLooping = false
                            player.start()
                            _state.value = NarrationState(activeKey = key, isLoading = false, isPlaying = true)
                        }.onFailure {
                            finishFromCallback(token, player, "Could not start playback.")
                        }
                    } else {
                        releaseDeferred(player)
                    }
                }
                setOnCompletionListener { player ->
                    // NEVER call stop()/reset()/release() synchronously inside OnCompletionListener:
                    // doing so corrupts NuPlayer/AudioTrack tail buffers on Android (crushed radio sound).
                    finishFromCallback(token, player, error = null)
                }
                setOnErrorListener { player, _, _ ->
                    finishFromCallback(token, player, error = "Could not play audio. Check connection.")
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        }.onFailure {
            abandonFocus()
            releaseMediaPlayer(immediateStop = false)
            _state.value = NarrationState(
                activeKey = key,
                isLoading = false,
                isPlaying = false,
                error = "Could not start playback."
            )
        }
    }

    /**
     * Safely finalizes a MediaPlayer from inside its completion or error callback.
     * Clears listeners and UI state immediately, then releases native resources on the next looper turn.
     */
    private fun finishFromCallback(token: Long, player: MediaPlayer, error: String?) {
        detachListeners(player)
        if (playbackToken == token) {
            playbackToken++
            if (mediaPlayer === player) {
                mediaPlayer = null
            }
            abandonFocus()
            _state.value = if (error != null) {
                NarrationState(isLoading = false, isPlaying = false, error = error)
            } else {
                NarrationState()
            }
        }
        releaseDeferred(player)
    }

    private fun detachListeners(player: MediaPlayer) {
        runCatching {
            player.setOnPreparedListener(null)
            player.setOnCompletionListener(null)
            player.setOnErrorListener(null)
            player.setOnBufferingUpdateListener(null)
        }
    }

    private fun releaseDeferred(player: MediaPlayer) {
        detachListeners(player)
        mainHandler.post {
            runCatching { player.release() }
        }
    }

    fun speakText(
        key: String,
        text: String,
        languageName: String
    ) {
        if (_state.value.activeKey == key && (_state.value.isPlaying || _state.value.isLoading)) {
            stop()
            return
        }
        stop()
        val token = ++playbackToken
        val cleanText = text.replace(Regex("\\s+"), " ").trim()
        if (cleanText.isBlank()) {
            _state.value = NarrationState(activeKey = key, error = "No text to read aloud.")
            return
        }
        val locale = when {
            languageName.equals("Urdu", ignoreCase = true) -> Locale("ur", "PK")
            languageName.equals("Arabic", ignoreCase = true) -> Locale("ar", "SA")
            else -> Locale.ENGLISH
        }

        requestFocus()
        _state.value = NarrationState(activeKey = key, isLoading = true, isPlaying = false)

        val runSpeak = {
            if (playbackToken != token) {
                // Superseded by another action or stop()
            } else {
                val engine = tts
                if (engine == null) {
                    abandonFocus()
                    _state.value = NarrationState(error = "Speech engine unavailable on this device.")
                } else {
                    val langResult = engine.setLanguage(locale)
                    if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine.setLanguage(Locale.getDefault())
                    }
                    engine.setSpeechRate(0.95f)
                    val chunks = splitIntoChunks(cleanText, maxLen = 3200)
                    if (chunks.isEmpty()) {
                        stop()
                    } else {
                        val lastIdx = chunks.lastIndex
                        val utterancePrefix = "${key}_${token}"
                        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                if (playbackToken == token && utteranceId?.startsWith(utterancePrefix) == true) {
                                    _state.value = NarrationState(activeKey = key, isLoading = false, isPlaying = true)
                                }
                            }

                            override fun onDone(utteranceId: String?) {
                                if (playbackToken == token && utteranceId == "${utterancePrefix}_$lastIdx") {
                                    mainHandler.post {
                                        if (playbackToken == token) {
                                            abandonFocus()
                                            _state.value = NarrationState()
                                        }
                                    }
                                }
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                if (playbackToken == token && utteranceId?.startsWith(utterancePrefix) == true) {
                                    mainHandler.post {
                                        if (playbackToken == token) {
                                            abandonFocus()
                                            _state.value = NarrationState(error = "Audio narration failed.")
                                        }
                                    }
                                }
                            }
                        })
                        chunks.forEachIndexed { idx, chunk ->
                            val mode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                            engine.speak(chunk, mode, null, "${utterancePrefix}_$idx")
                        }
                        _state.value = NarrationState(activeKey = key, isLoading = false, isPlaying = true)
                    }
                }
            }
        }

        if (ttsReady && tts != null) {
            runSpeak()
        } else {
            pendingTtsAction = runSpeak
            if (tts == null) {
                tts = TextToSpeech(context.applicationContext) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        ttsReady = true
                        val action = pendingTtsAction
                        pendingTtsAction = null
                        action?.invoke()
                    } else {
                        ttsReady = false
                        pendingTtsAction = null
                        abandonFocus()
                        _state.value = NarrationState(error = "Speech engine could not initialize.")
                    }
                }
            }
        }
    }

    fun clearError() {
        if (_state.value.error != null) {
            _state.value = _state.value.copy(error = null)
        }
    }

    fun stop() {
        playbackToken++
        pendingTtsAction = null
        releaseMediaPlayer(immediateStop = true)
        runCatching { tts?.stop() }
        abandonFocus()
        _state.value = NarrationState()
    }

    fun release() {
        stop()
        mainHandler.removeCallbacksAndMessages(null)
        runCatching { tts?.shutdown() }
        tts = null
        ttsReady = false
    }

    private fun releaseMediaPlayer(immediateStop: Boolean) {
        val mp = mediaPlayer ?: return
        mediaPlayer = null
        detachListeners(mp)
        if (immediateStop) {
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
        }
        runCatching { mp.release() }
    }

    private fun isValidLocalAudioFile(file: File): Boolean {
        if (!file.exists() || !file.isFile) return false
        val len = file.length()
        if (len < MIN_VALID_AUDIO_BYTES) return false
        return runCatching {
            val header = ByteArray(16)
            val read = file.inputStream().use { it.read(header) }
            isLikelyValidAudioBytes(header.copyOf(read.coerceAtLeast(0)), len)
        }.getOrDefault(false)
    }

    companion object {
        const val MIN_VALID_AUDIO_BYTES = 256L

        /**
         * Rejects empty/truncated files and HTML/JSON error bodies accidentally saved as .mp3.
         */
        fun isLikelyValidAudioBytes(header: ByteArray, sizeBytes: Long): Boolean {
            if (sizeBytes < MIN_VALID_AUDIO_BYTES || header.isEmpty()) return false
            val prefix = header.toString(Charsets.US_ASCII).trimStart().lowercase(Locale.ROOT)
            if (prefix.startsWith("<") || prefix.startsWith("{") || prefix.startsWith("http")) {
                return false
            }
            return true
        }

        internal fun splitIntoChunks(text: String, maxLen: Int = 3200): List<String> {
            val clean = text.trim()
            if (clean.isEmpty()) return emptyList()
            if (clean.length <= maxLen) return listOf(clean)
            val result = mutableListOf<String>()
            var start = 0
            while (start < clean.length) {
                var end = (start + maxLen).coerceAtMost(clean.length)
                if (end < clean.length) {
                    val lastSentence = clean.lastIndexOf('.', end)
                    val lastBreak = if (lastSentence > start + maxLen / 2) {
                        lastSentence + 1
                    } else {
                        clean.lastIndexOf(' ', end).takeIf { it > start + maxLen / 2 } ?: end
                    }
                    end = lastBreak
                }
                val chunk = clean.substring(start, end).trim()
                if (chunk.isNotEmpty()) result.add(chunk)
                start = end
            }
            return result
        }
    }
}
