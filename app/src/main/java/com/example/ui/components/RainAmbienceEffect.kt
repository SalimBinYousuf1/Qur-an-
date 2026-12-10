package com.example.ui.components

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R

internal const val RAIN_AMBIENCE_VOLUME = 0.33f

/**
 * Plays continuous looping rain & thunder ambience at exactly 33% volume across all screens
 * strictly when the Rain Glass theme is active, and stops/releases immediately on other themes
 * or when backgrounded.
 */
@Composable
fun RainAmbienceEffect(enabled: Boolean) {
    val isPreview = LocalInspectionMode.current
    val isRobolectric = remember {
        runCatching { Class.forName("org.robolectric.Robolectric") }.isSuccess
    }
    if (isPreview || isRobolectric || !enabled) return

    val context = LocalContext.current.applicationContext
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(enabled, lifecycleOwner) {
        var createdPlayer: MediaPlayer? = null
        val player = runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            MediaPlayer().also { mp ->
                createdPlayer = mp
                mp.setAudioAttributes(attrs)
                context.resources.openRawResourceFd(R.raw.rain_thunder_ambience).use { afd ->
                    mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                }
                mp.isLooping = true
                mp.prepare()
                mp.setVolume(RAIN_AMBIENCE_VOLUME, RAIN_AMBIENCE_VOLUME)
            }
        }.onFailure {
            runCatching { createdPlayer?.release() }
        }.getOrNull()

        if (player != null && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            runCatching {
                player.setVolume(RAIN_AMBIENCE_VOLUME, RAIN_AMBIENCE_VOLUME)
                player.start()
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            val p = player ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    runCatching {
                        p.setVolume(RAIN_AMBIENCE_VOLUME, RAIN_AMBIENCE_VOLUME)
                        if (!p.isPlaying) p.start()
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    runCatching {
                        if (p.isPlaying) p.pause()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            player?.let { p ->
                runCatching {
                    if (p.isPlaying) p.stop()
                }
                runCatching { p.release() }
            }
        }
    }
}
