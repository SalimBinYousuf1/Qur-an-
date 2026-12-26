package com.example.feature.audio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppContainer
import com.example.R
import com.example.data.download.DownloadRepository
import com.example.data.prefs.ArabicScript
import com.example.data.prefs.UserSettings
import com.example.data.quran.HdPageManager
import com.example.data.user.DownloadEntity
import com.example.data.user.DownloadKind
import com.example.data.user.DownloadStatus
import com.example.domain.model.TranslationPack
import com.example.ui.components.ActiveDownloadsCard
import com.example.ui.components.CardSection
import com.example.ui.components.QuranCard
import com.example.ui.components.QuranOpaqueDialog
import com.example.ui.components.QuranSnackbarHost
import com.example.ui.components.StandardTopBar
import com.example.ui.components.SurahRow
import com.example.ui.components.appBackdropBrush
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class DownloadsHubTab(val label: String) {
    ALL("All"),
    MUSHAFS("Mushafs"),
    AUDIO("Audio"),
    BOOKS("Translations"),
    SAVED("Saved")
}

@Composable
fun DownloadsScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenReciters: () -> Unit = {},
    onOpenPlayer: () -> Unit = {}
) {
    val colors = LocalQuranColors.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by container.preferences.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
    val surahs by container.quranRepository.observeAllSurahs().collectAsStateWithLifecycle(initialValue = emptyList())
    val allDownloads by container.downloadRepository.observeAllDownloads().collectAsStateWithLifecycle(initialValue = emptyList())
    val hdVersion by container.hdPageManager.cachedVersion.collectAsStateWithLifecycle()
    val activeBatchReciters by container.downloadRepository.activeBatchReciters.collectAsStateWithLifecycle()

    val isArabic = settings.language == "ar"
    val reciter = remember(settings.selectedReciterId) {
        container.catalogRepository.getReciter(settings.selectedReciterId)
    }

    val translationPacks = remember { container.catalogRepository.getTranslations() }
    val tafsirPacks = remember { container.catalogRepository.getTafsirs() }

    val audioDownloads = remember(allDownloads) {
        allDownloads.filter { it.kind == DownloadKind.AUDIO.name }
    }
    val audioDownloadMap = remember(audioDownloads) { audioDownloads.associateBy { it.packId } }
    val packDownloadMap = remember(allDownloads) {
        allDownloads.filter {
            it.kind == DownloadKind.TRANSLATION.name || it.kind == DownloadKind.TAFSIR.name
        }.associateBy { it.packId }
    }
    val activeDownloads = remember(allDownloads) {
        allDownloads.filter { it.status == DownloadStatus.DOWNLOADING.name }
    }
    val visibleDownloads = remember(allDownloads) {
        allDownloads.filter {
            it.status == DownloadStatus.DOWNLOADING.name ||
                it.status == DownloadStatus.PAUSED.name ||
                it.status == DownloadStatus.FAILED.name ||
                it.status == DownloadStatus.COMPLETED.name
        }
    }

    var selectedTab by remember { mutableStateOf(DownloadsHubTab.ALL) }
    var surahQuery by remember { mutableStateOf("") }
    var showOptionalUthmaniHd by remember { mutableStateOf(false) }
    var confirmDeletePack by remember { mutableStateOf<DownloadEntity?>(null) }
    var showClearAllConfirm by remember { mutableStateOf(false) }

    var bundledBytes by remember { mutableStateOf(container.downloadRepository.calculateInstalledPagesSizeBytes()) }
    LaunchedEffect(Unit) {
        bundledBytes = container.downloadRepository.getBundledPagesAndDbSizeBytes()
    }
    val audioBytes = remember(allDownloads) { container.downloadRepository.calculateDownloadedAudioBytes() }
    val packsBytes = remember(allDownloads) { container.downloadRepository.calculateDownloadedPacksBytes(allDownloads) }

    val downloadedCountForReciter = remember(audioDownloads, reciter.id) {
        audioDownloads.count {
            it.packId.startsWith("${reciter.id}:") && it.status == DownloadStatus.COMPLETED.name
        }
    }
    val isBatchActiveForReciter = reciter.id in activeBatchReciters

    val filteredSurahs = remember(surahs, surahQuery) {
        val q = surahQuery.trim().lowercase()
        if (q.isEmpty()) surahs
        else surahs.filter { s ->
            s.id.toString() == q ||
                s.nameEnglish.lowercase().contains(q) ||
                s.nameTransliteration.lowercase().contains(q) ||
                s.nameArabic.contains(q)
        }
    }

    fun retryOrResumeItem(item: DownloadEntity) {
        container.downloadRepository.resumeOrRetryDownload(
            item = item,
            onFailureMessage = { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }
        )
    }

    fun launchBatchDownload(surahIds: List<Int>) {
        container.downloadRepository.startBatchDownload(
            reciter = reciter,
            surahIds = surahIds,
            onFailureMessage = { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }
        )
    }

    val showMushafs = selectedTab == DownloadsHubTab.ALL || selectedTab == DownloadsHubTab.MUSHAFS
    val showAudio = selectedTab == DownloadsHubTab.ALL || selectedTab == DownloadsHubTab.AUDIO
    val showBooks = selectedTab == DownloadsHubTab.ALL || selectedTab == DownloadsHubTab.BOOKS
    val showSaved = selectedTab == DownloadsHubTab.ALL || selectedTab == DownloadsHubTab.SAVED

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
                    title = stringResource(R.string.downloads_title),
                    onBack = onBack
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("downloads_screen")
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Active download progress banner at top
                if (activeDownloads.isNotEmpty()) {
                    item(key = "active_downloads_banner") {
                        ActiveDownloadsCard(
                            activeDownloads = activeDownloads,
                            onCancel = { packId -> container.downloadRepository.cancelDownload(packId) }
                        )
                    }
                }

                // Storage Summary + Inline Mobile Data Toggle
                item(key = "storage_summary_card") {
                    CardSection {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Storage,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.storage_title),
                                        style = QuranTypographyTokens.SectionTitle,
                                        color = colors.textPrimary
                                    )
                                }
                                if (visibleDownloads.isNotEmpty()) {
                                    TextButton(
                                        onClick = { showClearAllConfirm = true },
                                        modifier = Modifier.testTag("downloads_clear_all")
                                    ) {
                                        Text(stringResource(R.string.clear_all_label), color = colors.primary)
                                    }
                                }
                            }

                            val totalStorageBytes = (bundledBytes + audioBytes + packsBytes).coerceAtLeast(1L)
                            val bundledFrac = (bundledBytes.toFloat() / totalStorageBytes.toFloat()).coerceIn(0.06f, 1f)
                            val audioFrac = (audioBytes.toFloat() / totalStorageBytes.toFloat()).coerceIn(0f, 1f)
                            val packsFrac = (packsBytes.toFloat() / totalStorageBytes.toFloat()).coerceIn(0f, 1f)

                            Text(
                                text = "Total Offline Footprint: ${formatBytesReadable(bundledBytes + audioBytes + packsBytes)}",
                                style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(colors.divider.copy(alpha = 0.45f)),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(bundledFrac)
                                        .fillMaxSize()
                                        .background(colors.primary)
                                )
                                if (audioBytes > 0L) {
                                    Box(
                                        modifier = Modifier
                                            .weight(audioFrac.coerceAtLeast(0.04f))
                                            .fillMaxSize()
                                            .background(Color(0xFF0EA5E9))
                                    )
                                }
                                if (packsBytes > 0L) {
                                    Box(
                                        modifier = Modifier
                                            .weight(packsFrac.coerceAtLeast(0.04f))
                                            .fillMaxSize()
                                            .background(Color(0xFFF59E0B))
                                    )
                                }
                            }
                            Text(
                                text = "Included with App (Uthmani + Imla'i + Text): ${formatBytesReadable(bundledBytes)}",
                                style = QuranTypographyTokens.Caption,
                                color = colors.textSecondary
                            )
                            Text(
                                text = "Downloaded Audio: ${formatBytesReadable(audioBytes)}  •  Books & Extra Pages: ${formatBytesReadable(packsBytes)}",
                                style = QuranTypographyTokens.Caption,
                                color = colors.textSecondary
                            )

                            Spacer(modifier = Modifier.height(2.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.primarySoft.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, colors.divider)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            scope.launch {
                                                container.preferences.setAllowMobileDataDownloads(!settings.allowMobileDataDownloads)
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Allow Mobile Data Downloads",
                                            style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = if (settings.allowMobileDataDownloads) {
                                                "ON — Download over Wi-Fi or mobile data anytime."
                                            } else {
                                                "OFF — Downloads wait for Wi-Fi connection."
                                            },
                                            style = QuranTypographyTokens.Caption,
                                            color = colors.textSecondary
                                        )
                                    }
                                    Switch(
                                        checked = settings.allowMobileDataDownloads,
                                        onCheckedChange = { enabled ->
                                            scope.launch { container.preferences.setAllowMobileDataDownloads(enabled) }
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                            checkedTrackColor = colors.primary
                                        ),
                                        modifier = Modifier.testTag("downloads_mobile_data_switch")
                                    )
                                }
                            }
                        }
                    }
                }

                // Section filter pills
                item(key = "downloads_tabs") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DownloadsHubTab.entries.forEach { tab ->
                            val isSelected = selectedTab == tab
                            val countSuffix = when (tab) {
                                DownloadsHubTab.AUDIO -> if (downloadedCountForReciter > 0) " ($downloadedCountForReciter)" else ""
                                DownloadsHubTab.SAVED -> if (visibleDownloads.isNotEmpty()) " (${visibleDownloads.size})" else ""
                                else -> ""
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isSelected) colors.primary else colors.surface,
                                border = BorderStroke(1.dp, if (isSelected) colors.primary else colors.divider),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .clickable { selectedTab = tab }
                                    .testTag("downloads_tab_${tab.name.lowercase()}")
                            ) {
                                Text(
                                    text = "${tab.label}$countSuffix",
                                    style = QuranTypographyTokens.Caption.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }

                // ── SECTION 1: MUSHAF SCRIPTS ───────────────────────────────────────
                if (showMushafs) {
                    item(key = "mushafs_header") {
                        HubSectionHeader(
                            icon = Icons.Outlined.MenuBook,
                            title = "Mushaf Scripts (Reading Pages)",
                            subtitle = "Uthmani & Imla'i are already built into the app offline — only Indo-Pak 13-line needs a one-time download."
                        )
                    }

                    // 1) Rasm Uthmani — Included Offline
                    item(key = "mushaf_uthmani") {
                        val packId = HdPageManager.HD_PACK_ID_UTHMANI
                        val hdCached = remember(hdVersion) { container.hdPageManager.cachedCount(ArabicScript.UTHMANI) }
                        val hdBytes = remember(hdVersion) { container.hdPageManager.cachedSizeBytes(ArabicScript.UTHMANI) }
                        val hdItem = allDownloads.firstOrNull {
                            it.kind == DownloadKind.HD_PAGES.name && it.packId == packId
                        }
                        val hdDownloading = hdItem?.status == DownloadStatus.DOWNLOADING.name
                        val hdUpgradeComplete = hdCached >= HdPageManager.TOTAL_PAGES

                        QuranCard(
                            containerColor = colors.surface,
                            borderColor = colors.primary.copy(alpha = 0.55f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Rasm Uthmani Mushaf (604 Pages)",
                                            style = QuranTypographyTokens.Body.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = "All 604 Madani Mushaf pages are pre-bundled inside this app. Ready to read offline anytime with no download required.",
                                            style = QuranTypographyTokens.Caption,
                                            color = colors.textSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    StatusPill(text = "Included", isHighlight = true)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = when {
                                            hdDownloading -> "Optional 1920px HD download: ${hdItem?.progressPercent ?: 0}%"
                                            hdUpgradeComplete -> "Optional 1920px HD cached (${formatBytesReadable(hdBytes)})"
                                            hdCached > 0 -> "Optional HD: $hdCached/604 pages (${formatBytesReadable(hdBytes)})"
                                            else -> "Optional: Ultra-sharp 1920px zoom pack (~95 MB)"
                                        },
                                        style = QuranTypographyTokens.Caption,
                                        color = colors.textSecondary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    when {
                                        hdDownloading -> TextButton(
                                            onClick = { container.downloadRepository.cancelDownload(packId) }
                                        ) { Text(stringResource(R.string.action_cancel), color = colors.primary) }
                                        hdUpgradeComplete -> TextButton(
                                            onClick = {
                                                scope.launch {
                                                    container.downloadRepository.deleteHdPagesPack(ArabicScript.UTHMANI)
                                                    snackbarHostState.showSnackbar("Optional HD cache removed. Built-in 604 pages stay offline.")
                                                }
                                            }
                                        ) { Text("Remove HD", color = colors.textSecondary) }
                                        !showOptionalUthmaniHd && hdCached == 0 -> TextButton(
                                            onClick = { showOptionalUthmaniHd = true }
                                        ) { Text("Options", color = colors.primary) }
                                        else -> TextButton(
                                            onClick = {
                                                container.downloadRepository.startHdPagesDownload(ArabicScript.UTHMANI) { msg ->
                                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                                }
                                            }
                                        ) {
                                            Text(
                                                text = if (hdCached > 0) "Resume HD" else "Get HD",
                                                color = colors.primary
                                            )
                                        }
                                    }
                                }
                                if (hdDownloading) {
                                    LinearProgressIndicator(
                                        progress = { (hdItem?.progressPercent ?: 0).coerceIn(0, 100) / 100f },
                                        color = colors.primary,
                                        trackColor = colors.primarySoft,
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                }
                            }
                        }
                    }

                    // 2) Imla'i Standard Script — Included Offline
                    item(key = "mushaf_imlaei") {
                        val packId = HdPageManager.HD_PACK_ID_IMLAEI
                        val cachedCount = remember(hdVersion) { container.hdPageManager.cachedCount(ArabicScript.IMLAEI) }
                        val cachedBytes = remember(hdVersion) { container.hdPageManager.cachedSizeBytes(ArabicScript.IMLAEI) }
                        val hdItem = allDownloads.firstOrNull {
                            it.kind == DownloadKind.HD_PAGES.name && it.packId == packId
                        }
                        val isBuilding = hdItem?.status == DownloadStatus.DOWNLOADING.name
                        val isAllCached = cachedCount >= HdPageManager.TOTAL_PAGES

                        QuranCard(
                            containerColor = colors.surface,
                            borderColor = colors.primary.copy(alpha = 0.55f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Imla'i Standard Mushaf (604 Pages)",
                                            style = QuranTypographyTokens.Body.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = "Built into the app using the bundled Qur'an database and Amiri font. Renders completely offline — zero internet needed.",
                                            style = QuranTypographyTokens.Caption,
                                            color = colors.textSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    StatusPill(text = "Included", isHighlight = true)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = when {
                                            isBuilding -> "Pre-rendering offline speed cache: ${hdItem?.progressPercent ?: 0}%"
                                            isAllCached -> "Speed cache ready: all 604 pages (${formatBytesReadable(cachedBytes)})"
                                            cachedCount > 0 -> "Speed cache: $cachedCount/604 pages (${formatBytesReadable(cachedBytes)})"
                                            else -> "Optional: Pre-render pages for instant page flipping (uses 0 KB data)"
                                        },
                                        style = QuranTypographyTokens.Caption,
                                        color = colors.textSecondary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    when {
                                        isBuilding -> TextButton(
                                            onClick = { container.downloadRepository.cancelDownload(packId) }
                                        ) { Text(stringResource(R.string.action_cancel), color = colors.primary) }
                                        isAllCached -> TextButton(
                                            onClick = {
                                                scope.launch {
                                                    container.downloadRepository.deleteHdPagesPack(ArabicScript.IMLAEI)
                                                    snackbarHostState.showSnackbar("Imla'i image cache cleared. Imla'i still works offline!")
                                                }
                                            }
                                        ) { Text("Clear Cache", color = colors.textSecondary) }
                                        else -> TextButton(
                                            onClick = {
                                                container.downloadRepository.startHdPagesDownload(ArabicScript.IMLAEI) { msg ->
                                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                                }
                                            }
                                        ) {
                                            Text(
                                                text = if (cachedCount > 0) "Finish Cache" else "Pre-cache",
                                                color = colors.primary
                                            )
                                        }
                                    }
                                }
                                if (isBuilding) {
                                    LinearProgressIndicator(
                                        progress = { (hdItem?.progressPercent ?: 0).coerceIn(0, 100) / 100f },
                                        color = colors.primary,
                                        trackColor = colors.primarySoft,
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                }
                            }
                        }
                    }

                    // 3) Indo-Pak 13-Line Mushaf (Pages 2–848) — Download Required for Offline
                    item(key = "mushaf_indopak") {
                        val packId = HdPageManager.HD_PACK_ID_INDOPAK
                        val cachedCount = remember(hdVersion) { container.hdPageManager.cachedCount(ArabicScript.INDOPAK) }
                        val cachedBytes = remember(hdVersion) { container.hdPageManager.cachedSizeBytes(ArabicScript.INDOPAK) }
                        val totalPages = HdPageManager.totalPagesFor(ArabicScript.INDOPAK)
                        val hdItem = allDownloads.firstOrNull {
                            it.kind == DownloadKind.HD_PAGES.name && it.packId == packId
                        }
                        val isDownloading = hdItem?.status == DownloadStatus.DOWNLOADING.name
                        val isComplete = hdItem?.status == DownloadStatus.COMPLETED.name || cachedCount >= totalPages

                        QuranCard(
                            containerColor = if (isDownloading) colors.primarySoft else colors.surface,
                            borderColor = if (isDownloading || isComplete) colors.primary else colors.divider
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Indo-Pak 13-Line Mushaf (Pages 2–848)",
                                            style = QuranTypographyTokens.Body.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = when {
                                                isDownloading -> "Downloading 30 authentic Juz PDFs (${hdItem?.progressPercent ?: 0}%)"
                                                isComplete -> "All 30 Juz PDFs ready offline (${formatBytesReadable(cachedBytes)}). Works without internet."
                                                cachedCount > 0 -> "$cachedCount / $totalPages pages cached (${formatBytesReadable(cachedBytes)}). Resume to save all 30 Juz."
                                                else -> "Not bundled — download once (~48 MB, 30 authentic scanned 13-line Juz PDFs) for offline reading."
                                            },
                                            style = QuranTypographyTokens.Caption,
                                            color = if (isDownloading || isComplete) colors.primary else colors.textSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    StatusPill(
                                        text = when {
                                            isComplete -> "Ready"
                                            isDownloading -> "${hdItem?.progressPercent ?: 0}%"
                                            else -> "Download"
                                        },
                                        isHighlight = isComplete || isDownloading
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    when {
                                        isDownloading -> TextButton(
                                            onClick = { container.downloadRepository.cancelDownload(packId) }
                                        ) { Text(stringResource(R.string.action_cancel), color = colors.primary) }
                                        isComplete -> IconButton(
                                            onClick = {
                                                scope.launch {
                                                    container.downloadRepository.deleteHdPagesPack(ArabicScript.INDOPAK)
                                                    snackbarHostState.showSnackbar("Indo-Pak 13-Line offline cache cleared.")
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = stringResource(R.string.action_delete),
                                                tint = colors.textSecondary
                                            )
                                        }
                                        else -> OutlinedButton(
                                            onClick = {
                                                container.downloadRepository.startHdPagesDownload(ArabicScript.INDOPAK) { msg ->
                                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, colors.primary),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = colors.primarySoft,
                                                contentColor = colors.primary
                                            ),
                                            modifier = Modifier.testTag("download_indopak_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.CloudDownload,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (cachedCount > 0) stringResource(R.string.action_resume) else "Download (~48 MB)",
                                                style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                        }
                                    }
                                }
                                if (isDownloading) {
                                    LinearProgressIndicator(
                                        progress = { (hdItem?.progressPercent ?: 0).coerceIn(0, 100) / 100f },
                                        color = colors.primary,
                                        trackColor = colors.surface,
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                }
                            }
                        }
                    }
                }

                // ── SECTION 2: QUR'AN AUDIO (RECITER & 114 SURAHS) ──────────────────
                if (showAudio) {
                    item(key = "audio_header") {
                        HubSectionHeader(
                            icon = Icons.Outlined.Headphones,
                            title = "Qur'an Audio (Reciter & Surahs)",
                            subtitle = "Pick a Qari and download individual Surahs or Juz 'Amma for offline MP3 recitation. Inside the reader, tapping a single ayah streams only that ayah."
                        )
                    }

                    // Reciter Picker Card (matching Settings / Audio)
                    item(key = "downloads_reciter_card") {
                        CardSection(
                            modifier = Modifier
                                .clickable(onClick = onOpenReciters)
                                .testTag("downloads_reciter_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Selected Reciter (Qari)",
                                        style = QuranTypographyTokens.Caption,
                                        color = colors.textSecondary
                                    )
                                    Text(
                                        text = reciter.displayName(isArabic),
                                        style = QuranTypographyTokens.SectionTitle,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "${reciter.displayStyle(isArabic)} • ${reciter.bitrateKbps} kbps • $downloadedCountForReciter / 114 Surahs downloaded",
                                        style = QuranTypographyTokens.Caption,
                                        color = colors.textSecondary
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = "Change Reciter",
                                    tint = colors.textSecondary
                                )
                            }
                        }
                    }

                    // Batch download actions
                    item(key = "downloads_batch_card") {
                        CardSection {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Quick Audio Packs",
                                        style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary
                                    )
                                    if (isBatchActiveForReciter) {
                                        TextButton(onClick = {
                                            container.downloadRepository.cancelDownload("batch:${reciter.id}")
                                        }) {
                                            Text(stringResource(R.string.action_cancel), color = colors.primary)
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { launchBatchDownload((78..114).toList()) },
                                        enabled = downloadedCountForReciter < 114,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, colors.divider),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = colors.primarySoft,
                                            contentColor = colors.primary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("downloads_batch_juz_amma")
                                    ) {
                                        Text(
                                            text = "Juz 'Amma (37)",
                                            style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { launchBatchDownload((1..114).toList()) },
                                        enabled = downloadedCountForReciter < 114,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, colors.divider),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = colors.surface,
                                            contentColor = colors.textPrimary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("downloads_batch_all")
                                    ) {
                                        Text(
                                            text = "Full Qur'an (114)",
                                            style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Search Surahs
                    item(key = "downloads_surah_search") {
                        OutlinedTextField(
                            value = surahQuery,
                            onValueChange = { surahQuery = it },
                            placeholder = { Text("Search Surah by name or number (1–114)...", style = QuranTypographyTokens.Caption) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.textSecondary)
                            },
                            trailingIcon = {
                                if (surahQuery.isNotEmpty()) {
                                    IconButton(onClick = { surahQuery = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = colors.textSecondary)
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.primary,
                                unfocusedBorderColor = colors.divider,
                                focusedContainerColor = colors.surface,
                                unfocusedContainerColor = colors.surface,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("downloads_surah_search")
                        )
                    }

                    itemsIndexed(filteredSurahs, key = { _, s -> "dl_surah_${s.id}" }) { _, surah ->
                        val packId = container.downloadRepository.audioPackId(reciter.id, surah.id)
                        val dl = audioDownloadMap[packId]
                        val status = dl?.status

                        QuranCard(cornerRadius = 18.dp) {
                            SurahRow(
                                surah = surah,
                                isArabicUi = isArabic,
                                onClick = {
                                    when (status) {
                                        DownloadStatus.COMPLETED.name -> {
                                            scope.launch {
                                                val ok = container.audioController.playSurah(surah.id, 1, reciter.id)
                                                if (ok) withContext(Dispatchers.Main) { onOpenPlayer() }
                                            }
                                        }
                                        DownloadStatus.DOWNLOADING.name -> Unit
                                        else -> {
                                            container.downloadRepository.startSurahDownload(reciter, surah.id) { msg ->
                                                scope.launch { snackbarHostState.showSnackbar(msg) }
                                            }
                                        }
                                    }
                                },
                                trailingContent = {
                                    when (status) {
                                        DownloadStatus.COMPLETED.name -> {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = {
                                                        scope.launch {
                                                            val ok = container.audioController.playSurah(surah.id, 1, reciter.id)
                                                            if (ok) withContext(Dispatchers.Main) { onOpenPlayer() }
                                                        }
                                                    },
                                                    modifier = Modifier.testTag("dl_play_surah_${surah.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.PlayArrow,
                                                        contentDescription = "Play Surah",
                                                        tint = colors.primary
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { confirmDeletePack = dl },
                                                    modifier = Modifier.testTag("dl_del_surah_${surah.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.DeleteOutline,
                                                        contentDescription = stringResource(R.string.action_delete),
                                                        tint = colors.textSecondary
                                                    )
                                                }
                                            }
                                        }
                                        DownloadStatus.DOWNLOADING.name -> {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "${dl.progressPercent}%",
                                                    style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                                                    color = colors.primary
                                                )
                                                IconButton(
                                                    onClick = { container.downloadRepository.cancelDownload(packId) },
                                                    modifier = Modifier.testTag("dl_cancel_surah_${surah.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Close,
                                                        contentDescription = stringResource(R.string.action_cancel),
                                                        tint = colors.primary
                                                    )
                                                }
                                            }
                                        }
                                        DownloadStatus.PAUSED.name, DownloadStatus.FAILED.name -> {
                                            TextButton(
                                                onClick = {
                                                    container.downloadRepository.startSurahDownload(reciter, surah.id) { msg ->
                                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                                    }
                                                },
                                                modifier = Modifier.testTag("dl_retry_surah_${surah.id}")
                                            ) {
                                                Text(
                                                    text = if (status == DownloadStatus.PAUSED.name) stringResource(R.string.action_resume) else stringResource(R.string.action_retry),
                                                    color = colors.primary
                                                )
                                            }
                                        }
                                        else -> {
                                            IconButton(
                                                onClick = {
                                                    container.downloadRepository.startSurahDownload(reciter, surah.id) { msg ->
                                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                                    }
                                                },
                                                modifier = Modifier.testTag("dl_surah_${surah.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.CloudDownload,
                                                    contentDescription = "Download Surah ${surah.id}",
                                                    tint = colors.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }

                // ── SECTION 3: TRANSLATIONS & TAFSIRS ───────────────────────────────
                if (showBooks) {
                    item(key = "translations_header") {
                        HubSectionHeader(
                            icon = Icons.Outlined.Translate,
                            title = "Translations (Verse Meanings)",
                            subtitle = "Sahih International (English) is already built in. Download other languages or Urdu/English scholars to read offline."
                        )
                    }
                    items(translationPacks, key = { "pack_tr_${it.id}" }) { pack ->
                        PackDownloadCard(
                            pack = pack,
                            dl = packDownloadMap[pack.id],
                            onDownload = {
                                container.downloadRepository.startTranslationPackDownload(
                                    pack = pack,
                                    onFailureMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                )
                            },
                            onCancel = { container.downloadRepository.cancelDownload(pack.id) },
                            onDelete = { packDownloadMap[pack.id]?.let { confirmDeletePack = it } }
                        )
                    }

                    item(key = "tafsirs_header") {
                        HubSectionHeader(
                            icon = Icons.Outlined.AutoStories,
                            title = "Tafsirs (Commentary & Explanation)",
                            subtitle = "Detailed scholarly explanations of verses in English, Urdu, and Arabic."
                        )
                    }
                    items(tafsirPacks, key = { "pack_tf_${it.id}" }) { pack ->
                        PackDownloadCard(
                            pack = pack,
                            dl = packDownloadMap[pack.id],
                            onDownload = {
                                container.downloadRepository.startTranslationPackDownload(
                                    pack = pack,
                                    onFailureMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                )
                            },
                            onCancel = { container.downloadRepository.cancelDownload(pack.id) },
                            onDelete = { packDownloadMap[pack.id]?.let { confirmDeletePack = it } }
                        )
                    }
                }

                // ── SECTION 4: SAVED & ACTIVE DOWNLOADS MANAGER ─────────────────────
                if (showSaved) {
                    item(key = "saved_header") {
                        HubSectionHeader(
                            icon = Icons.Outlined.Storage,
                            title = "Saved & Active Downloads",
                            subtitle = if (visibleDownloads.isEmpty()) {
                                "Optional Surahs, books, or Indo-Pak pages you download will appear here so you can pause, retry, or remove them."
                            } else {
                                "Manage all downloaded files below."
                            }
                        )
                    }

                    if (visibleDownloads.isEmpty()) {
                        item(key = "downloads_empty") {
                            QuranCard {
                                Text(
                                    text = "No optional downloads yet. Uthmani (604 pages), Imla'i (604 pages), and Sahih International are already built in and ready offline.",
                                    style = QuranTypographyTokens.Caption,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(visibleDownloads, key = { "saved_${it.kind}_${it.packId}" }) { item ->
                            val isDownloading = item.status == DownloadStatus.DOWNLOADING.name
                            val isPaused = item.status == DownloadStatus.PAUSED.name
                            val isFailed = item.status == DownloadStatus.FAILED.name
                            QuranCard(
                                containerColor = if (isDownloading) colors.primarySoft else colors.surface,
                                borderColor = if (isDownloading) colors.primary else colors.divider
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.title,
                                                style = QuranTypographyTokens.Body,
                                                color = colors.textPrimary
                                            )
                                            val kindLabel = when (item.kind) {
                                                DownloadKind.AUDIO.name -> "Surah Audio"
                                                DownloadKind.HD_PAGES.name -> "Mushaf Pages"
                                                DownloadKind.TAFSIR.name -> "Tafsir Book"
                                                else -> "Translation"
                                            }
                                            val statusText = when {
                                                isDownloading -> stringResource(R.string.downloading_status_pct, item.progressPercent.coerceIn(0, 100))
                                                isPaused -> "$kindLabel • ${stringResource(R.string.audio_paused_pct, item.progressPercent.coerceIn(0, 99))}"
                                                isFailed -> "$kindLabel • ${stringResource(R.string.audio_failed_label)}"
                                                else -> "$kindLabel • ${formatBytesReadable(item.sizeBytes)} • Ready Offline"
                                            }
                                            Text(
                                                text = statusText,
                                                style = QuranTypographyTokens.Caption,
                                                color = if (isDownloading || isPaused || isFailed) colors.primary else colors.textSecondary
                                            )
                                        }
                                        if (isDownloading) {
                                            TextButton(onClick = { container.downloadRepository.cancelDownload(item.packId) }) {
                                                Text(stringResource(R.string.action_cancel), color = colors.primary)
                                            }
                                        } else {
                                            if (isPaused || isFailed) {
                                                TextButton(onClick = { retryOrResumeItem(item) }) {
                                                    Text(
                                                        text = if (isPaused) stringResource(R.string.action_resume) else stringResource(R.string.action_retry),
                                                        color = colors.primary
                                                    )
                                                }
                                            }
                                            IconButton(onClick = { confirmDeletePack = item }) {
                                                Icon(
                                                    imageVector = Icons.Outlined.DeleteOutline,
                                                    contentDescription = stringResource(R.string.action_delete),
                                                    tint = colors.textSecondary
                                                )
                                            }
                                        }
                                    }
                                    if (isDownloading || isPaused) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        LinearProgressIndicator(
                                            progress = { item.progressPercent.coerceIn(0, 100) / 100f },
                                            color = colors.primary,
                                            trackColor = colors.surface,
                                            strokeCap = StrokeCap.Round,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(50))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    confirmDeletePack?.let { pack ->
        val popupColors = colors.asPopup()
        QuranOpaqueDialog(
            onDismissRequest = { confirmDeletePack = null },
            extendedColors = popupColors,
            title = { Text(pack.title, style = QuranTypographyTokens.SectionTitle, color = popupColors.textPrimary) },
            text = { Text(stringResource(R.string.delete_audio_confirm), style = QuranTypographyTokens.Body, color = popupColors.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        when (pack.kind) {
                            DownloadKind.AUDIO.name -> container.downloadRepository.deleteAudioPack(pack.packId)
                            DownloadKind.HD_PAGES.name -> {
                                val script = HdPageManager.scriptForPackId(pack.packId) ?: ArabicScript.UTHMANI
                                container.downloadRepository.deleteHdPagesPack(script)
                            }
                            else -> container.catalogRepository.getPack(pack.packId)?.let {
                                container.downloadRepository.deleteTranslationPack(it)
                            }
                        }
                        confirmDeletePack = null
                    }
                }) {
                    Text(stringResource(R.string.action_delete), color = popupColors.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeletePack = null }) {
                    Text(stringResource(R.string.action_cancel), color = popupColors.textSecondary)
                }
            }
        )
    }

    if (showClearAllConfirm) {
        val popupColors = colors.asPopup()
        QuranOpaqueDialog(
            onDismissRequest = { showClearAllConfirm = false },
            extendedColors = popupColors,
            title = { Text("Clear optional downloads?", style = QuranTypographyTokens.SectionTitle, color = popupColors.textPrimary) },
            text = {
                Text(
                    text = "Remove downloaded audio (${formatBytesReadable(audioBytes)}) and offline translations/tafsirs (${formatBytesReadable(packsBytes)})? Built-in Uthmani, Imla'i, and Sahih International stay offline.",
                    style = QuranTypographyTokens.Body,
                    color = popupColors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        container.audioController.stop()
                        container.downloadRepository.clearAllAudioCache()
                        container.downloadRepository.clearAllDownloadedPacks()
                        showClearAllConfirm = false
                        snackbarHostState.showSnackbar("All optional downloads cleared.")
                    }
                }) {
                    Text(stringResource(R.string.action_delete), color = popupColors.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllConfirm = false }) {
                    Text(stringResource(R.string.action_cancel), color = popupColors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun HubSectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    val colors = LocalQuranColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = title,
                style = QuranTypographyTokens.SectionTitle,
                color = colors.textPrimary
            )
        }
        Text(
            text = subtitle,
            style = QuranTypographyTokens.Caption,
            color = colors.textSecondary
        )
    }
}

@Composable
private fun StatusPill(
    text: String,
    isHighlight: Boolean
) {
    val colors = LocalQuranColors.current
    Surface(
        shape = RoundedCornerShape(50),
        color = if (isHighlight) colors.primarySoft else colors.surface,
        border = BorderStroke(1.dp, if (isHighlight) colors.primary.copy(alpha = 0.45f) else colors.divider)
    ) {
        Text(
            text = text,
            style = QuranTypographyTokens.Caption.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = if (isHighlight) colors.primary else colors.textSecondary,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun PackDownloadCard(
    pack: TranslationPack,
    dl: DownloadEntity?,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalQuranColors.current
    val isDownloading = dl?.status == DownloadStatus.DOWNLOADING.name
    val isComplete = pack.bundled || dl?.status == DownloadStatus.COMPLETED.name
    val hasHumanAudio = DownloadRepository.hasTranslationAudio(pack.id)
    val approxLabel = if (pack.approxSizeKb >= 1024) {
        "~%.1f MB".format(pack.approxSizeKb / 1024.0)
    } else {
        "~${pack.approxSizeKb} KB"
    }

    QuranCard(
        containerColor = if (isDownloading) colors.primarySoft else colors.surface,
        borderColor = if (isDownloading || isComplete) colors.primary.copy(alpha = 0.45f) else colors.divider
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = pack.name,
                            style = QuranTypographyTokens.Body.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (hasHumanAudio) {
                            StatusPill(text = "Audio", isHighlight = true)
                        }
                    }
                    Text(
                        text = buildString {
                            append("${pack.language} • ${pack.translator}")
                            if (!pack.bundled) append(" • $approxLabel")
                            if (isDownloading) append(" • Downloading ${dl?.progressPercent ?: 0}%")
                        },
                        style = QuranTypographyTokens.Caption,
                        color = colors.textSecondary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                when {
                    pack.bundled -> StatusPill(text = "Included", isHighlight = true)
                    isDownloading -> TextButton(onClick = onCancel) {
                        Text(stringResource(R.string.action_cancel), color = colors.primary)
                    }
                    isComplete -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Downloaded",
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.action_delete),
                                tint = colors.textSecondary
                            )
                        }
                    }
                    else -> IconButton(
                        onClick = onDownload,
                        modifier = Modifier.testTag("dl_pack_${pack.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudDownload,
                            contentDescription = "Download ${pack.name}",
                            tint = colors.primary
                        )
                    }
                }
            }
            if (isDownloading) {
                LinearProgressIndicator(
                    progress = { (dl?.progressPercent ?: 0).coerceIn(0, 100) / 100f },
                    color = colors.primary,
                    trackColor = colors.surface,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
        }
    }
}
