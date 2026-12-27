package com.example.feature.reader

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.example.R

/**
 * Low-latency [SoundPool] player backed by a genuine recorded hardcover-book
 * page turn ([R.raw.page_turn_real]) for landscape two-page book mode.
 *
 * Replaces the previous synthetic noise-filter buzz with a single clean,
 * smooth, natural paper flip.
 */
internal class PaperTurnSoundPlayer(context: Context? = null) {
    private val isRobolectric: Boolean by lazy {
        runCatching { Class.forName("org.robolectric.Robolectric") }.isSuccess
    }

    @Volatile
    private var released = false

    @Volatile
    private var loaded = false

    private var soundId: Int = 0
    private var activeStreamId: Int = 0
    private var soundPool: SoundPool? = null

    init {
        if (context != null && !isRobolectric) {
            runCatching {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val pool = SoundPool.Builder()
                    .setMaxStreams(2)
                    .setAudioAttributes(attrs)
                    .build()
                pool.setOnLoadCompleteListener { _, id, status ->
                    if (id == soundId && status == 0) {
                        loaded = true
                    }
                }
                soundId = pool.load(context.applicationContext, R.raw.page_turn_real, 1)
                soundPool = pool
            }
        }
    }

    fun playFullTurn() {
        play(volume = 0.58f, rate = 1.0f)
    }

    fun playQuickSettle() {
        play(volume = 0.36f, rate = 1.08f)
    }

    fun playDragRelease(completingTurn: Boolean) {
        if (completingTurn) {
            play(volume = 0.50f, rate = 1.02f)
        } else {
            // Cancelled drag back onto the stack: softer settle without sounding like a full flip
            play(volume = 0.24f, rate = 1.12f)
        }
    }

    private fun play(volume: Float, rate: Float) {
        if (released || !loaded || isRobolectric) return
        val pool = soundPool ?: return
        val id = soundId
        if (id == 0) return
        runCatching {
            if (activeStreamId != 0) {
                pool.stop(activeStreamId)
            }
            val safeVol = volume.coerceIn(0f, 1f)
            val safeRate = rate.coerceIn(0.8f, 1.35f)
            activeStreamId = pool.play(id, safeVol, safeVol, 1, 0, safeRate)
        }
    }

    fun release() {
        released = true
        loaded = false
        val pool = soundPool
        soundPool = null
        runCatching {
            if (activeStreamId != 0) pool?.stop(activeStreamId)
            pool?.release()
        }
        activeStreamId = 0
        soundId = 0
    }
}
