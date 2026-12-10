package com.example.ui.components

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

internal const val DAY_NIGHT_AMBIENCE_VOLUME = DayNightCycleMath.MAX_AMBIENCE_VOLUME

/**
 * Plays continuous looping daytime birds & nighttime crickets crossfaded smoothly
 * in sync with [DayNightCycleClock] at up to 33% total volume across all screens,
 * strictly when the Day & Night Transition theme is active.
 */
@Composable
fun DayNightAmbienceEffect(enabled: Boolean) {
    val isPreview = LocalInspectionMode.current
    val isRobolectric = remember {
        runCatching { Class.forName("org.robolectric.Robolectric") }.isSuccess
    }
    if (isPreview || isRobolectric || !enabled) return

    val context = LocalContext.current.applicationContext
    val lifecycleOwner = LocalLifecycleOwner.current

    var birdsPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var cricketsPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    fun applySynchronizedVolumes(bp: MediaPlayer?, cp: MediaPlayer?) {
        val phase = DayNightCycleClock.currentPhase()
        val birdsGain = DayNightCycleMath.birdsVolume(phase, DAY_NIGHT_AMBIENCE_VOLUME)
        val cricketsGain = DayNightCycleMath.cricketsVolume(phase, DAY_NIGHT_AMBIENCE_VOLUME)
        runCatching { bp?.setVolume(birdsGain, birdsGain) }
        runCatching { cp?.setVolume(cricketsGain, cricketsGain) }
    }

    DisposableEffect(enabled, lifecycleOwner) {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        fun createPreparedPlayer(rawResId: Int): MediaPlayer? {
            var created: MediaPlayer? = null
            return runCatching {
                MediaPlayer().also { mp ->
                    created = mp
                    mp.setAudioAttributes(attrs)
                    context.resources.openRawResourceFd(rawResId).use { afd ->
                        mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    }
                    mp.isLooping = true
                    mp.prepare()
                }
            }.onFailure {
                runCatching { created?.release() }
            }.getOrNull()
        }

        val bp = createPreparedPlayer(R.raw.day_birds_ambience)
        val cp = createPreparedPlayer(R.raw.night_crickets_ambience)

        birdsPlayer = bp
        cricketsPlayer = cp
        applySynchronizedVolumes(bp, cp)

        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            runCatching { if (bp != null && !bp.isPlaying) bp.start() }
            runCatching { if (cp != null && !cp.isPlaying) cp.start() }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    applySynchronizedVolumes(bp, cp)
                    runCatching { if (bp != null && !bp.isPlaying) bp.start() }
                    runCatching { if (cp != null && !cp.isPlaying) cp.start() }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    runCatching { if (bp != null && bp.isPlaying) bp.pause() }
                    runCatching { if (cp != null && cp.isPlaying) cp.pause() }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            birdsPlayer = null
            cricketsPlayer = null
            listOfNotNull(bp, cp).forEach { p ->
                runCatching {
                    if (p.isPlaying) p.stop()
                }
                runCatching { p.release() }
            }
        }
    }

    LaunchedEffect(enabled, birdsPlayer, cricketsPlayer) {
        val bp = birdsPlayer
        val cp = cricketsPlayer
        if (!enabled || (bp == null && cp == null)) return@LaunchedEffect
        while (isActive) {
            applySynchronizedVolumes(bp, cp)
            delay(250L)
        }
    }
}
