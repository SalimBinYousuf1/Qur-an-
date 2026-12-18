package com.example.feature.reader

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure-Kotlin PCM synthesizer and low-latency Android [AudioTrack] player producing
 * a realistic paper-turn rustle sound strictly for landscape two-page book mode.
 *
 * Acoustic model matches the reference Web Audio engine:
 * - Filtered pink-ish cotton paper grain noise (`b0`, `b1`, `b2` IIR poles)
 * - Soft swell envelope (`sin(PI * t^0.85) * (0.65 + 0.35 * sin(t * PI * 3.1))`)
 * - Highpass filter at 420 Hz (removes low rumble)
 * - Sweeping biquad bandpass filter (`1450 -> 2600 -> 980 Hz`, Q = 0.85)
 * - Attack / exponential decay gain contour
 */
internal class PaperTurnSoundPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val isRobolectric: Boolean by lazy {
        runCatching { Class.forName("org.robolectric.Robolectric") }.isSuccess
    }

    @Volatile
    private var released = false

    @Volatile
    private var activeTrack: AudioTrack? = null

    fun playFullTurn() {
        play(durationSec = 0.44f, intensity = 0.58f)
    }

    fun playQuickSettle() {
        play(durationSec = 0.24f, intensity = 0.40f)
    }

    fun playDragRelease(completingTurn: Boolean) {
        if (completingTurn) {
            play(durationSec = 0.34f, intensity = 0.44f)
        } else {
            play(durationSec = 0.24f, intensity = 0.36f)
        }
    }

    private fun play(durationSec: Float, intensity: Float) {
        if (released || isRobolectric) return
        scope.launch {
            runCatching {
                val pcm = generatePaperRustlePcm(
                    durationSec = durationSec,
                    intensity = intensity,
                    sampleRate = SAMPLE_RATE
                )
                if (released || pcm.isEmpty()) return@runCatching

                val bufferSizeBytes = pcm.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSizeBytes)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                val previous = activeTrack
                activeTrack = track
                runCatching {
                    previous?.stop()
                    previous?.release()
                }

                track.write(pcm, 0, pcm.size)
                track.play()
            }
        }
    }

    fun release() {
        released = true
        val track = activeTrack
        activeTrack = null
        runCatching {
            track?.stop()
            track?.release()
        }
        scope.cancel()
    }

    companion object {
        const val SAMPLE_RATE = 22_050

        /**
         * Generates mono 16-bit PCM samples of a soft cotton-paper rustle.
         * Safe to call in plain JVM unit tests (no Android runtime dependencies).
         */
        fun generatePaperRustlePcm(
            durationSec: Float = 0.42f,
            intensity: Float = 0.55f,
            sampleRate: Int = SAMPLE_RATE,
            seed: Long = System.nanoTime()
        ): ShortArray {
            val safeDuration = durationSec.coerceIn(0.08f, 1.5f)
            val safeIntensity = intensity.coerceIn(0.05f, 1.0f)
            val safeRate = sampleRate.coerceIn(8_000, 48_000)
            val length = (safeRate * safeDuration).toInt().coerceAtLeast(1)
            val out = ShortArray(length)
            val rng = Random(seed)

            // Pink noise filter state
            var b0 = 0.0
            var b1 = 0.0
            var b2 = 0.0

            // Highpass (420 Hz) biquad state
            val hpOmega = 2.0 * PI * 420.0 / safeRate
            val hpCos = cos(hpOmega)
            val hpSin = sin(hpOmega)
            val hpAlpha = hpSin / (2.0 * 0.7071)
            val hpA0 = 1.0 + hpAlpha
            val hpB0 = ((1.0 + hpCos) / 2.0) / hpA0
            val hpB1 = (-(1.0 + hpCos)) / hpA0
            val hpB2 = ((1.0 + hpCos) / 2.0) / hpA0
            val hpA1 = (-2.0 * hpCos) / hpA0
            val hpA2 = (1.0 - hpAlpha) / hpA0
            var hpX1 = 0.0
            var hpX2 = 0.0
            var hpY1 = 0.0
            var hpY2 = 0.0

            // Time-varying bandpass (1450 -> 2600 -> 980 Hz, Q = 0.85) state
            var bpX1 = 0.0
            var bpX2 = 0.0
            var bpY1 = 0.0
            var bpY2 = 0.0
            val q = 0.85

            val peakGain = 0.65 * safeIntensity
            val attackEnd = 0.18

            for (i in 0 until length) {
                val t = i.toDouble() / length.toDouble()
                val white = rng.nextDouble() * 2.0 - 1.0

                b0 = 0.99 * b0 + white * 0.08
                b1 = 0.92 * b1 + white * 0.14
                b2 = 0.60 * b2 + white * 0.22

                val swell = sin(PI * t.pow(0.85)) * (0.65 + 0.35 * sin(t * PI * 3.1))
                val x = (b0 + b1 + b2) * swell * 0.55

                // Highpass stage
                val hpY = hpB0 * x + hpB1 * hpX1 + hpB2 * hpX2 - hpA1 * hpY1 - hpA2 * hpY2
                hpX2 = hpX1
                hpX1 = x
                hpY2 = hpY1
                hpY1 = hpY

                // Exponential frequency sweep matching HTML Web Audio engine
                val freq = if (t <= 0.42) {
                    val u = t / 0.42
                    1450.0 * (2600.0 / 1450.0).pow(u)
                } else {
                    val u = (t - 0.42) / 0.58
                    2600.0 * (980.0 / 2600.0).pow(u)
                }
                val bpOmega = 2.0 * PI * freq / safeRate
                val bpCos = cos(bpOmega)
                val bpAlpha = sin(bpOmega) / (2.0 * q)
                val bpA0 = 1.0 + bpAlpha
                val bpB0 = bpAlpha / bpA0
                val bpB2 = -bpAlpha / bpA0
                val bpA1 = (-2.0 * bpCos) / bpA0
                val bpA2 = (1.0 - bpAlpha) / bpA0

                val bpY = bpB0 * hpY + bpB2 * bpX2 - bpA1 * bpY1 - bpA2 * bpY2
                bpX2 = bpX1
                bpX1 = hpY
                bpY2 = bpY1
                bpY1 = bpY

                // Gain envelope (fast smooth attack, gentle exponential decay)
                val env = if (t < attackEnd) {
                    t / attackEnd
                } else {
                    val u = (t - attackEnd) / (1.0 - attackEnd)
                    (0.001).pow(u)
                }

                // Soft limiter to prevent clipping while keeping airy presence
                val sample = (bpY * env * peakGain * 2.4).coerceIn(-0.98, 0.98)
                out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }
            return out
        }
    }
}
