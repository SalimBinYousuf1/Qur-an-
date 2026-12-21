package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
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
 */
class NarrationAudioPlayer(private val context: Context) {

    private val _state = MutableStateFlow(NarrationState())
    val state: StateFlow<NarrationState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingTtsAction: (() -> Unit)? = null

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
        val hasLocal = localFile != null && localFile.exists() && localFile.length() > 0L
        if (!hasLocal && streamUrl.isNullOrBlank()) {
            _state.value = NarrationState(activeKey = key, error = "Audio not available.")
            return
        }

        _state.value = NarrationState(activeKey = key, isLoading = true, isPlaying = false, error = null)
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                if (hasLocal) {
                    setDataSource(localFile!!.absolutePath)
                } else {
                    setDataSource(streamUrl!!)
                }
                setOnPreparedListener { player ->
                    if (_state.value.activeKey == key) {
                        player.start()
                        _state.value = NarrationState(activeKey = key, isLoading = false, isPlaying = true)
                    } else {
                        runCatching { player.release() }
                    }
                }
                setOnCompletionListener {
                    if (_state.value.activeKey == key) {
                        stop()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (_state.value.activeKey == key) {
                        releaseMediaPlayer()
                        _state.value = NarrationState(
                            activeKey = key,
                            isLoading = false,
                            isPlaying = false,
                            error = "Could not play audio. Check connection."
                        )
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        }.onFailure {
            releaseMediaPlayer()
            _state.value = NarrationState(
                activeKey = key,
                isLoading = false,
                isPlaying = false,
                error = "Could not start playback."
            )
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

        _state.value = NarrationState(activeKey = key, isLoading = true, isPlaying = false)

        val runSpeak = {
            val engine = tts
            if (engine == null) {
                _state.value = NarrationState(activeKey = key, error = "Speech engine unavailable on this device.")
            } else {
                val langResult = engine.setLanguage(locale)
                if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    // Graceful fallback to device default voice if specific locale pack isn't installed
                    engine.setLanguage(Locale.getDefault())
                }
                engine.setSpeechRate(0.95f)
                val chunks = splitIntoChunks(cleanText, maxLen = 3200)
                if (chunks.isEmpty()) {
                    stop()
                } else {
                    val lastIdx = chunks.lastIndex
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            if (_state.value.activeKey == key) {
                                _state.value = NarrationState(activeKey = key, isLoading = false, isPlaying = true)
                            }
                        }

                        override fun onDone(utteranceId: String?) {
                            if (utteranceId == "${key}_$lastIdx" && _state.value.activeKey == key) {
                                _state.value = NarrationState()
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            if (_state.value.activeKey == key) {
                                _state.value = NarrationState(activeKey = key, error = "Audio narration failed.")
                            }
                        }
                    })
                    chunks.forEachIndexed { idx, chunk ->
                        val mode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                        engine.speak(chunk, mode, null, "${key}_$idx")
                    }
                    _state.value = NarrationState(activeKey = key, isLoading = false, isPlaying = true)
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
                        _state.value = NarrationState(
                            activeKey = key,
                            error = "Speech engine could not initialize."
                        )
                    }
                }
            }
        }
    }

    fun stop() {
        pendingTtsAction = null
        releaseMediaPlayer()
        runCatching { tts?.stop() }
        _state.value = NarrationState()
    }

    fun release() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
        ttsReady = false
    }

    private fun releaseMediaPlayer() {
        mediaPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
        mediaPlayer = null
    }

    companion object {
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
