package com.example.feature.hub

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.OfflinePin
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.CardSection
import com.example.ui.components.QuranSnackbarHost
import com.example.ui.components.StandardTopBar
import com.example.ui.components.Tactile3DIconBadge
import com.example.ui.components.TactileHapticOnPress
import com.example.ui.components.appBackdropBrush
import com.example.ui.components.tactile3DPress
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

enum class NasheedCategory(val label: String) {
    ALL("All"),
    ADHAN("Adhan"),
    NASHEED("Nasheed"),
    IMPORTED("My Audio")
}

data class NasheedTrack(
    val id: String,
    val title: String,
    val artist: String,
    val category: NasheedCategory,
    val remoteUrl: String? = null,
    val localFilePath: String? = null,
    val sourceNote: String = ""
)

object IslamicAudioLibrary {
    val curatedTracks: List<NasheedTrack> = listOf(
        NasheedTrack(
            id = "nasheed_tala_al_badru_1",
            title = "Tala'al Badru 'Alayna",
            artist = "Traditional Medinan Nasheed",
            category = NasheedCategory.NASHEED,
            remoteUrl = "https://archive.org/download/the-best-of-islamic-music-vol.-3-loving-the-beloved-pbuh-/Tala%27al%20Badru%20%D8%B7%D9%84%D8%B9%20%D8%A7%D9%84%D8%A8%D8%AF%D8%B1%20%D8%B9%D9%84%D9%8A%D9%86%D8%A7.mp3",
            sourceNote = "Internet Archive • Real recording"
        ),
        NasheedTrack(
            id = "nasheed_bright_moon",
            title = "The Bright Moon (Tala'al Badru)",
            artist = "Classic Choral Praise",
            category = NasheedCategory.NASHEED,
            remoteUrl = "https://archive.org/download/the-best-of-islamic-music-vol.-3-loving-the-beloved-pbuh-/The%20Bright%20Moon%20%28%20Tala%27al%20Badru%20%29%20-%20%D8%B7%D9%84%D8%B9%20%D8%A7%D9%84%D8%A8%D8%AF%D8%B1%20%D8%B9%D9%84%D9%8A%D9%86%D8%A7.mp3",
            sourceNote = "Internet Archive • Real recording"
        ),
        NasheedTrack(
            id = "adhan_makkah_1",
            title = "Makkah Grand Mosque Adhan",
            artist = "Masjid al-Haram Style",
            category = NasheedCategory.ADHAN,
            remoteUrl = "https://www.islamcan.com/audio/adhan/azan1.mp3",
            sourceNote = "IslamCan • Live / Offline downloadable"
        ),
        NasheedTrack(
            id = "adhan_madinah_2",
            title = "Madinah Prophet's Mosque Adhan",
            artist = "Al-Masjid an-Nabawi Style",
            category = NasheedCategory.ADHAN,
            remoteUrl = "https://www.islamcan.com/audio/adhan/azan2.mp3",
            sourceNote = "IslamCan • Live / Offline downloadable"
        ),
        NasheedTrack(
            id = "adhan_classic_3",
            title = "Classic Hijazi Adhan",
            artist = "Traditional Muezzin",
            category = NasheedCategory.ADHAN,
            remoteUrl = "https://www.islamcan.com/audio/adhan/azan3.mp3",
            sourceNote = "IslamCan • Live / Offline downloadable"
        ),
        NasheedTrack(
            id = "adhan_cairo_4",
            title = "Egyptian Melodic Adhan",
            artist = "Cairo Recitation Tradition",
            category = NasheedCategory.ADHAN,
            remoteUrl = "https://www.islamcan.com/audio/adhan/azan4.mp3",
            sourceNote = "IslamCan • Live / Offline downloadable"
        ),
        NasheedTrack(
            id = "adhan_fajr_5",
            title = "Dawn / Fajr Adhan",
            artist = "Calm Morning Call",
            category = NasheedCategory.ADHAN,
            remoteUrl = "https://www.islamcan.com/audio/adhan/azan5.mp3",
            sourceNote = "IslamCan • Live / Offline downloadable"
        ),
        NasheedTrack(
            id = "adhan_serene_6",
            title = "Serene Haramain Adhan",
            artist = "Devotional Call to Prayer",
            category = NasheedCategory.ADHAN,
            remoteUrl = "https://www.islamcan.com/audio/adhan/azan6.mp3",
            sourceNote = "IslamCan • Live / Offline downloadable"
        )
    )
}

private fun nasheedCacheDir(context: Context): File =
    File(context.filesDir, "nasheeds").apply { mkdirs() }

private fun importedNasheedDir(context: Context): File =
    File(context.filesDir, "nasheeds_imported").apply { mkdirs() }

private fun offlineFileForTrack(context: Context, track: NasheedTrack): File {
    return if (track.localFilePath != null) File(track.localFilePath)
    else File(nasheedCacheDir(context), "${track.id}.mp3")
}

private fun loadImportedTracks(context: Context): List<NasheedTrack> {
    val dir = importedNasheedDir(context)
    val files = dir.listFiles()?.sortedByDescending { it.lastModified() }.orEmpty()
    return files.map { file ->
        val rawName = file.nameWithoutExtension
        val displayTitle = rawName.substringAfter("__", rawName).replace("_", " ").ifBlank { "Imported Audio" }
        NasheedTrack(
            id = "imported_${file.name}",
            title = displayTitle,
            artist = "Imported from Device",
            category = NasheedCategory.IMPORTED,
            localFilePath = file.absolutePath,
            sourceNote = "Stored locally • 100% offline"
        )
    }
}

private fun resolveDisplayName(context: Context, uri: Uri): String {
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return c.getString(idx) ?: "Islamic Audio"
            }
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/') ?: "Islamic Audio"
}

@Composable
fun RingtonesScreen(onBack: () -> Unit) {
    val colors = LocalQuranColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedCategory by remember { mutableStateOf(NasheedCategory.ALL) }
    var activeId by remember { mutableStateOf<String?>(null) }
    var bufferingId by remember { mutableStateOf<String?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var alertsExpanded by remember { mutableStateOf(false) }

    val downloadingIds = remember { mutableStateMapOf<String, Boolean>() }
    val offlineMap = remember { mutableStateMapOf<String, Boolean>() }
    var importedTracks by remember { mutableStateOf<List<NasheedTrack>>(emptyList()) }

    fun refreshOfflineState() {
        IslamicAudioLibrary.curatedTracks.forEach { t ->
            val f = offlineFileForTrack(context, t)
            offlineMap[t.id] = f.exists() && f.length() > 1024L
        }
        importedTracks = loadImportedTracks(context)
        importedTracks.forEach { t -> offlineMap[t.id] = true }
    }

    LaunchedEffect(Unit) { refreshOfflineState() }

    fun stopPreview() {
        runCatching {
            mediaPlayer?.stop()
        }
        runCatching {
            mediaPlayer?.release()
        }
        mediaPlayer = null
        activeId = null
        bufferingId = null
    }

    fun playNasheed(track: NasheedTrack) {
        if (activeId == track.id || bufferingId == track.id) {
            stopPreview()
            return
        }
        stopPreview()
        val localFile = offlineFileForTrack(context, track)
        val hasLocal = localFile.exists() && localFile.length() > 1024L
        val targetDataSource = when {
            hasLocal -> localFile.absolutePath
            !track.remoteUrl.isNullOrBlank() -> track.remoteUrl
            else -> {
                scope.launch { snackbarHostState.showSnackbar("Audio source unavailable.") }
                return
            }
        }

        bufferingId = track.id
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(targetDataSource)
                setOnPreparedListener { player ->
                    if (bufferingId == track.id) {
                        bufferingId = null
                        activeId = track.id
                        player.start()
                    } else {
                        runCatching { player.release() }
                    }
                }
                setOnCompletionListener { player ->
                    if (mediaPlayer === player) {
                        activeId = null
                        bufferingId = null
                        runCatching { player.release() }
                        mediaPlayer = null
                    }
                }
                setOnErrorListener { player, _, _ ->
                    if (mediaPlayer === player) {
                        activeId = null
                        bufferingId = null
                        runCatching { player.release() }
                        mediaPlayer = null
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                "Could not stream this track. Connect to internet or import your own MP3."
                            )
                        }
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        }.onFailure {
            stopPreview()
            scope.launch {
                snackbarHostState.showSnackbar("Could not open audio file.")
            }
        }
    }

    fun playRawAlert(item: RingtoneItem) {
        if (activeId == item.id) {
            stopPreview()
            return
        }
        stopPreview()
        runCatching {
            val mp = MediaPlayer.create(context, item.rawRes) ?: return
            mp.setOnCompletionListener {
                activeId = null
                runCatching { it.release() }
                if (mediaPlayer === it) mediaPlayer = null
            }
            mp.start()
            mediaPlayer = mp
            activeId = item.id
        }
    }

    fun downloadTrackOffline(track: NasheedTrack) {
        val urlStr = track.remoteUrl ?: return
        if (downloadingIds[track.id] == true) return
        downloadingIds[track.id] = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val dest = offlineFileForTrack(context, track)
                    val tmp = File(dest.parentFile, "${dest.name}.part")
                    var currentUrl = urlStr
                    var conn: HttpURLConnection? = null
                    var redirects = 0
                    while (redirects < 5) {
                        conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                            connectTimeout = 15_000
                            readTimeout = 25_000
                            instanceFollowRedirects = true
                            setRequestProperty("User-Agent", "QuranCompanionAndroid/1.0")
                        }
                        val code = conn.responseCode
                        if (code in 300..399) {
                            val location = conn.getHeaderField("Location")
                            conn.disconnect()
                            if (location.isNullOrBlank()) error("Empty redirect")
                            currentUrl = location
                            redirects++
                            continue
                        }
                        if (code !in 200..299) {
                            conn.disconnect()
                            error("HTTP $code")
                        }
                        break
                    }
                    conn?.inputStream?.use { input ->
                        tmp.outputStream().use { out ->
                            input.copyTo(out)
                        }
                    }
                    conn?.disconnect()
                    if (tmp.length() < 4096L) {
                        tmp.delete()
                        error("File too small")
                    }
                    if (dest.exists()) dest.delete()
                    tmp.renameTo(dest)
                }.isSuccess
            }
            downloadingIds[track.id] = false
            refreshOfflineState()
            snackbarHostState.showSnackbar(
                if (ok) "Saved \"${track.title}\" for offline listening"
                else "Download failed. Check internet connection and try again."
            )
        }
    }

    fun deleteOfflineTrack(track: NasheedTrack) {
        if (activeId == track.id || bufferingId == track.id) stopPreview()
        val f = offlineFileForTrack(context, track)
        runCatching { if (f.exists()) f.delete() }
        refreshOfflineState()
        scope.launch { snackbarHostState.showSnackbar("Removed local copy of \"${track.title}\"") }
    }

    val importAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    val originalName = resolveDisplayName(context, uri)
                    val ext = originalName.substringAfterLast('.', "mp3").lowercase()
                        .takeIf { it in setOf("mp3", "m4a", "wav", "ogg", "aac", "flac") } ?: "mp3"
                    val base = originalName.substringBeforeLast('.')
                        .replace(Regex("[^a-zA-Z0-9 _-]"), "")
                        .trim()
                        .take(40)
                        .ifBlank { "My_Nasheed" }
                        .replace(" ", "_")
                    val target = File(
                        importedNasheedDir(context),
                        "${System.currentTimeMillis()}__${base}.$ext"
                    )
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        target.outputStream().use { out -> input.copyTo(out) }
                    } ?: error("Cannot open audio stream")
                    target
                }.getOrNull()
            }
            if (saved != null) {
                refreshOfflineState()
                selectedCategory = NasheedCategory.IMPORTED
                snackbarHostState.showSnackbar("Imported audio for offline playback & ringtones")
            } else {
                snackbarHostState.showSnackbar("Could not import selected audio file")
            }
        }
    }

    suspend fun exportAudioToMediaStore(
        id: String,
        title: String,
        mimeType: String,
        ext: String,
        asNotification: Boolean,
        writeTo: (java.io.OutputStream) -> Unit
    ): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val dir = if (asNotification) Environment.DIRECTORY_NOTIFICATIONS else Environment.DIRECTORY_RINGTONES
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "$id.$ext")
                put(MediaStore.MediaColumns.TITLE, title)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.Audio.Media.IS_RINGTONE, !asNotification)
                put(MediaStore.Audio.Media.IS_NOTIFICATION, asNotification)
                put(MediaStore.Audio.Media.IS_ALARM, true)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, dir)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext null
            resolver.openOutputStream(uri)?.use { out -> writeTo(out) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
            }
            uri
        }.getOrNull()
    }

    fun applyRingtoneOrSave(
        id: String,
        title: String,
        mimeType: String,
        ext: String,
        type: Int,
        label: String,
        setAsDefault: Boolean,
        writeTo: (java.io.OutputStream) -> Unit
    ) {
        scope.launch {
            val asNotif = type == RingtoneManager.TYPE_NOTIFICATION
            val uri = exportAudioToMediaStore(id, title, mimeType, ext, asNotif, writeTo)
            if (uri == null) {
                snackbarHostState.showSnackbar("Could not save audio on this device")
                return@launch
            }
            if (!setAsDefault) {
                snackbarHostState.showSnackbar("Saved \"$title\" to $label folder")
                return@launch
            }
            if (Settings.System.canWrite(context)) {
                val ok = runCatching {
                    RingtoneManager.setActualDefaultRingtoneUri(context, type, uri)
                }.isSuccess
                snackbarHostState.showSnackbar(
                    if (ok) "Set \"$title\" as default $label"
                    else "Saved to $label folder. Pick it in system Sound settings."
                )
            } else {
                snackbarHostState.showSnackbar("Saved to $label. Allow Modify System Settings to set directly.")
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                            data = Uri.parse("package:${context.packageName}")
                        }
                    )
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopPreview() }
    }

    val allTracks = remember(importedTracks) {
        importedTracks + IslamicAudioLibrary.curatedTracks
    }
    val visibleTracks = remember(allTracks, selectedCategory) {
        when (selectedCategory) {
            NasheedCategory.ALL -> allTracks
            else -> allTracks.filter { it.category == selectedCategory }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackdropBrush())
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { QuranSnackbarHost(snackbarHostState) },
            topBar = {
                StandardTopBar(
                    title = "Nasheeds, Naat & Adhan",
                    onBack = onBack
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("ringtones_screen")
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                        .padding(padding),
                    contentPadding = PaddingValues(
                        horizontal = QuranDimens.ScreenHorizontalPadding,
                        vertical = 12.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        CardSection {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Tactile3DIconBadge(
                                        icon = Icons.Outlined.MusicNote,
                                        contentDescription = null,
                                        accentColor = Color(0xFF0F766E),
                                        isDark = colors.isDark,
                                        size = 44.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Real Recorded Audio",
                                            style = QuranTypographyTokens.SectionTitle,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = "Stream real Adhan & classic Nasheeds, download them for offline use, or import your own Naat / Hamd MP3s.",
                                            style = QuranTypographyTokens.Caption,
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        runCatching { importAudioLauncher.launch(arrayOf("audio/*")) }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.primary,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("import_nasheed_button")
                                ) {
                                    Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Import My Nasheed / Naat / Hamd",
                                        style = QuranTypographyTokens.Body.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(NasheedCategory.entries) { cat ->
                                val count = if (cat == NasheedCategory.ALL) allTracks.size
                                else allTracks.count { it.category == cat }
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text("${cat.label} ($count)") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.primary,
                                        selectedLabelColor = Color.White,
                                        containerColor = colors.surface,
                                        labelColor = colors.textPrimary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selectedCategory == cat,
                                        borderColor = colors.divider,
                                        selectedBorderColor = colors.primary
                                    ),
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                    }

                    if (visibleTracks.isEmpty() && selectedCategory == NasheedCategory.IMPORTED) {
                        item {
                            CardSection {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Tactile3DIconBadge(
                                        icon = Icons.Outlined.AudioFile,
                                        contentDescription = null,
                                        accentColor = Color(0xFF6366F1),
                                        isDark = colors.isDark,
                                        size = 48.dp
                                    )
                                    Text(
                                        text = "No imported audio yet",
                                        style = QuranTypographyTokens.SectionTitle,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "Tap \"Import My Nasheed / Naat / Hamd\" above to add any MP3, M4A, or WAV from your device for offline playback and ringtones.",
                                        style = QuranTypographyTokens.Caption,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    items(visibleTracks, key = { it.id }) { track ->
                        val isPlaying = activeId == track.id
                        val isBuffering = bufferingId == track.id
                        val isOffline = offlineMap[track.id] == true
                        val isDownloading = downloadingIds[track.id] == true
                        val accent = when (track.category) {
                            NasheedCategory.ADHAN -> Color(0xFF0E7490)
                            NasheedCategory.NASHEED -> Color(0xFF15803D)
                            NasheedCategory.IMPORTED -> Color(0xFF7C3AED)
                            NasheedCategory.ALL -> colors.primary
                        }
                        val playInteraction = remember { MutableInteractionSource() }
                        val playPressed by playInteraction.collectIsPressedAsState()
                        TactileHapticOnPress(playInteraction)

                        CardSection {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        onClick = { playNasheed(track) },
                                        interactionSource = playInteraction,
                                        shape = CircleShape,
                                        color = if (isPlaying) colors.primaryDark else accent,
                                        tonalElevation = 0.dp,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .tactile3DPress(playPressed)
                                            .testTag("nasheed_play_${track.id}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (isBuffering) {
                                                CircularProgressIndicator(
                                                    color = Color.White,
                                                    strokeWidth = 2.5.dp,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                                    contentDescription = if (isPlaying) "Stop" else "Play ${track.title}",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            style = QuranTypographyTokens.SectionTitle,
                                            color = colors.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${track.artist} • ${track.category.label}",
                                            style = QuranTypographyTokens.Caption,
                                            color = colors.textSecondary
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isOffline) Icons.Outlined.OfflinePin else Icons.Outlined.CloudDownload,
                                                contentDescription = null,
                                                tint = if (isOffline) Color(0xFF15803D) else colors.textTertiary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = if (isOffline) "Offline Ready" else track.sourceNote,
                                                style = QuranTypographyTokens.Caption.copy(
                                                    fontWeight = if (isOffline) FontWeight.SemiBold else FontWeight.Normal
                                                ),
                                                color = if (isOffline) Color(0xFF15803D) else colors.textTertiary
                                            )
                                        }
                                    }
                                    if (isOffline) {
                                        IconButton(
                                            onClick = { deleteOfflineTrack(track) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Remove offline copy",
                                                tint = colors.textSecondary
                                            )
                                        }
                                    } else if (track.remoteUrl != null) {
                                        IconButton(
                                            onClick = { downloadTrackOffline(track) },
                                            enabled = !isDownloading,
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            if (isDownloading) {
                                                CircularProgressIndicator(
                                                    color = colors.primary,
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Outlined.Download,
                                                    contentDescription = "Download offline",
                                                    tint = colors.primary
                                                )
                                            }
                                        }
                                    }
                                }

                                if (isOffline) {
                                    val localFile = offlineFileForTrack(context, track)
                                    val ext = localFile.extension.ifBlank { "mp3" }.lowercase()
                                    val mime = when (ext) {
                                        "m4a" -> "audio/mp4"
                                        "wav" -> "audio/wav"
                                        "ogg" -> "audio/ogg"
                                        "aac" -> "audio/aac"
                                        "flac" -> "audio/flac"
                                        else -> "audio/mpeg"
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                applyRingtoneOrSave(
                                                    id = track.id,
                                                    title = track.title,
                                                    mimeType = mime,
                                                    ext = ext,
                                                    type = RingtoneManager.TYPE_RINGTONE,
                                                    label = "Ringtone",
                                                    setAsDefault = true
                                                ) { out -> localFile.inputStream().use { it.copyTo(out) } }
                                            },
                                            border = BorderStroke(1.dp, colors.divider),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.primary)
                                            Spacer(modifier = Modifier.size(4.dp))
                                            Text("Ringtone", style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary, maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                applyRingtoneOrSave(
                                                    id = track.id,
                                                    title = track.title,
                                                    mimeType = mime,
                                                    ext = ext,
                                                    type = RingtoneManager.TYPE_NOTIFICATION,
                                                    label = "Notification",
                                                    setAsDefault = true
                                                ) { out -> localFile.inputStream().use { it.copyTo(out) } }
                                            },
                                            border = BorderStroke(1.dp, colors.divider),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.primary)
                                            Spacer(modifier = Modifier.size(4.dp))
                                            Text("Alert", style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Clearly labeled collapsible section for the 5 short offline notification chimes
                    item {
                        CardSection {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { alertsExpanded = !alertsExpanded }
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Tactile3DIconBadge(
                                        icon = Icons.Outlined.GraphicEq,
                                        contentDescription = null,
                                        accentColor = Color(0xFFB45309),
                                        isDark = colors.isDark,
                                        size = 40.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Offline Short Alerts (5)",
                                            style = QuranTypographyTokens.SectionTitle,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = "Built-in minimal chimes for brief prayer notifications",
                                            style = QuranTypographyTokens.Caption,
                                            color = colors.textSecondary
                                        )
                                    }
                                    Icon(
                                        imageVector = if (alertsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = null,
                                        tint = colors.textSecondary
                                    )
                                }

                                AnimatedVisibility(visible = alertsExpanded) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        IslamicHubData.ringtones.forEach { item ->
                                            val isPlaying = activeId == item.id
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Surface(
                                                    onClick = { playRawAlert(item) },
                                                    shape = CircleShape,
                                                    color = if (isPlaying) colors.primaryDark else colors.primary,
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .testTag("alert_play_${item.id}")
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                                            contentDescription = if (isPlaying) "Stop" else "Play ${item.title}",
                                                            tint = Color.White
                                                        )
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(item.title, style = QuranTypographyTokens.Body.copy(fontWeight = FontWeight.Medium), color = colors.textPrimary)
                                                    Text("${item.category} • ${item.durationLabel}", style = QuranTypographyTokens.Caption, color = colors.textSecondary)
                                                }
                                                IconButton(
                                                    onClick = {
                                                        applyRingtoneOrSave(
                                                            id = item.id,
                                                            title = item.title,
                                                            mimeType = "audio/wav",
                                                            ext = "wav",
                                                            type = RingtoneManager.TYPE_NOTIFICATION,
                                                            label = "Notification",
                                                            setAsDefault = true
                                                        ) { out ->
                                                            context.resources.openRawResource(item.rawRes).use { it.copyTo(out) }
                                                        }
                                                    },
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.NotificationsActive,
                                                        contentDescription = "Set ${item.title} as notification alert",
                                                        tint = colors.primary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}
