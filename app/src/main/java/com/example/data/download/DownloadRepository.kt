package com.example.data.download

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.prefs.AppPreferences
import com.example.data.quran.CatalogRepository
import com.example.data.quran.HdPageManager
import com.example.data.quran.QuranRepository
import com.example.data.user.DownloadDao
import com.example.data.user.DownloadEntity
import com.example.data.user.DownloadKind
import com.example.data.user.DownloadStatus
import com.example.data.user.DownloadedTranslationAyahEntity
import com.example.domain.model.Reciter
import com.example.domain.model.TranslationPack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit

enum class NetworkCheckResult {
    OK, OFFLINE, WIFI_REQUIRED
}

class DownloadRepository(
    private val context: Context,
    private val downloadDao: DownloadDao,
    private val quranRepo: QuranRepository,
    private val catalogRepo: CatalogRepository,
    private val prefs: AppPreferences,
    private val hdPageManager: HdPageManager = HdPageManager(context)
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val activeCalls = ConcurrentHashMap<String, CopyOnWriteArrayList<Call>>()
    private val cancelledIds = ConcurrentHashMap.newKeySet<String>()

    private val _activeBatchReciters = MutableStateFlow<Set<String>>(emptySet())
    val activeBatchReciters: StateFlow<Set<String>> = _activeBatchReciters.asStateFlow()

    @Volatile
    private var cachedBundledSizeBytes: Long = -1L

    fun observeAllDownloads(): Flow<List<DownloadEntity>> = downloadDao.observeAll()
    fun observeAudioDownloads(): Flow<List<DownloadEntity>> = downloadDao.observeByKind(DownloadKind.AUDIO.name)

    fun audioPackId(reciterId: String, surahId: Int): String = "$reciterId:$surahId"
    fun batchPackId(reciterId: String): String = "batch:$reciterId"

    fun audioSurahDir(reciterId: String, surahId: Int): File =
        File(context.filesDir, "audio/$reciterId/$surahId")

    fun audioAyahFile(reciterId: String, surahId: Int, ayahNumber: Int): File =
        File(audioSurahDir(reciterId, surahId), "$ayahNumber.mp3")

    suspend fun reconcileStaleDownloads() = withContext(Dispatchers.IO) {
        val all = downloadDao.getAll()
        for (item in all) {
            if (item.kind == DownloadKind.AUDIO.name && item.status == DownloadStatus.COMPLETED.name) {
                val parts = item.packId.split(":")
                val surahId = parts.getOrNull(1)?.toIntOrNull()
                val reciterId = parts.getOrNull(0)
                val valid = if (reciterId != null && surahId != null) {
                    val dir = audioSurahDir(reciterId, surahId)
                    val surah = quranRepo.getSurah(surahId)
                    val manifestOk = File(dir, "manifest.sha256").exists()
                    val mp3Count = dir.listFiles { f -> f.isFile && f.extension == "mp3" }?.size ?: 0
                    dir.exists() && manifestOk && surah != null && mp3Count >= surah.ayahCount
                } else {
                    false
                }
                if (!valid) {
                    downloadDao.delete(item.kind, item.packId)
                }
                continue
            }
            if (item.status == DownloadStatus.DOWNLOADING.name && activeJobs[item.packId]?.isActive != true) {
                if (item.kind == DownloadKind.AUDIO.name) {
                    val parts = item.packId.split(":")
                    val dir = if (parts.size == 2) {
                        parts[1].toIntOrNull()?.let { audioSurahDir(parts[0], it) }
                    } else null
                    dir?.listFiles { f -> f.name.endsWith(".part") }?.forEach { it.delete() }
                    val actualBytes = dir?.listFiles { f -> f.isFile && f.extension == "mp3" && f.length() > 0L }
                        ?.sumOf { it.length() } ?: 0L
                    if (actualBytes > 0L) {
                        downloadDao.upsert(
                            item.copy(
                                status = DownloadStatus.PAUSED.name,
                                sizeBytes = actualBytes
                            )
                        )
                    } else {
                        downloadDao.delete(item.kind, item.packId)
                    }
                } else {
                    downloadDao.delete(item.kind, item.packId)
                }
            }
        }
    }

    suspend fun isSurahDownloaded(reciterId: String, surahId: Int): Boolean {
        val entity = downloadDao.get(DownloadKind.AUDIO.name, audioPackId(reciterId, surahId))
        if (entity?.status != DownloadStatus.COMPLETED.name) return false
        val dir = audioSurahDir(reciterId, surahId)
        if (!dir.exists()) return false
        val surah = quranRepo.getSurah(surahId) ?: return false
        val firstOk = audioAyahFile(reciterId, surahId, 1).let { it.exists() && it.length() > 0L }
        val lastOk = audioAyahFile(reciterId, surahId, surah.ayahCount).let { it.exists() && it.length() > 0L }
        val manifestOk = File(dir, "manifest.sha256").exists()
        val mp3Count = dir.listFiles { f -> f.isFile && f.extension == "mp3" }?.size ?: 0
        return firstOk && lastOk && manifestOk && mp3Count >= surah.ayahCount
    }

    fun isAyahAudioDownloaded(reciterId: String, surahId: Int, ayahNumber: Int): Boolean {
        val f = audioAyahFile(reciterId, surahId, ayahNumber)
        return f.exists() && f.length() > 0L
    }

    fun translationAudioFile(langKey: String, surahId: Int, ayahNumber: Int): File =
        File(File(context.filesDir, "audio_trans/$langKey/$surahId"), "$ayahNumber.mp3")

    suspend fun downloadSingleAyahAudio(
        reciter: Reciter,
        surahId: Int,
        ayahNumber: Int
    ): Result<File> = withContext(Dispatchers.IO) {
        val targetFile = audioAyahFile(reciter.id, surahId, ayahNumber)
        if (targetFile.exists() && targetFile.length() > 0L) {
            return@withContext Result.success(targetFile)
        }
        when (checkNetworkPermission()) {
            NetworkCheckResult.OFFLINE ->
                return@withContext Result.failure(IllegalStateException("Connect to the internet to download this ayah."))
            NetworkCheckResult.WIFI_REQUIRED ->
                return@withContext Result.failure(IllegalStateException("Connect to Wi-Fi or allow mobile data in Settings."))
            NetworkCheckResult.OK -> Unit
        }
        val dir = audioSurahDir(reciter.id, surahId)
        dir.mkdirs()
        val partFile = File(dir, "$ayahNumber.mp3.part")
        val url = reciter.ayahAudioUrl(surahId, ayahNumber)
        val key = "ayah:${reciter.id}:$surahId:$ayahNumber"
        cancelledIds.remove(key)
        runCatching {
            downloadWithResume(url, partFile, targetFile, listOf(key))
            if (!targetFile.exists() || targetFile.length() <= 0L) {
                throw IllegalStateException("Audio file was empty.")
            }
            targetFile
        }.onFailure {
            partFile.delete()
        }
    }

    suspend fun downloadTranslationAyahAudio(
        translationPackId: String,
        surahId: Int,
        ayahNumber: Int
    ): Result<File> = withContext(Dispatchers.IO) {
        val langKey = translationAudioLangKey(translationPackId)
            ?: return@withContext Result.failure(IllegalStateException("No audio edition available for this language."))
        val targetFile = translationAudioFile(langKey, surahId, ayahNumber)
        if (targetFile.exists() && targetFile.length() > 0L) {
            return@withContext Result.success(targetFile)
        }
        val url = translationAudioUrlForPack(translationPackId, surahId, ayahNumber)
            ?: return@withContext Result.failure(IllegalStateException("No audio URL available."))
        when (checkNetworkPermission()) {
            NetworkCheckResult.OFFLINE ->
                return@withContext Result.failure(IllegalStateException("Connect to the internet to stream or download translation audio."))
            NetworkCheckResult.WIFI_REQUIRED ->
                return@withContext Result.failure(IllegalStateException("Connect to Wi-Fi or allow mobile data in Settings."))
            NetworkCheckResult.OK -> Unit
        }
        targetFile.parentFile?.mkdirs()
        val partFile = File(targetFile.parentFile, "$ayahNumber.mp3.part")
        val key = "tr_audio:$langKey:$surahId:$ayahNumber"
        cancelledIds.remove(key)
        runCatching {
            downloadWithResume(url, partFile, targetFile, listOf(key))
            if (!targetFile.exists() || targetFile.length() <= 0L) {
                throw IllegalStateException("Translation audio was empty.")
            }
            targetFile
        }.onFailure {
            partFile.delete()
        }
    }

    suspend fun fetchOrCacheTranslationForAyah(
        translationId: String,
        surahId: Int,
        ayahNumber: Int,
        globalIndex: Int
    ): String? = withContext(Dispatchers.IO) {
        if (translationId == "none") return@withContext null
        val local = quranRepo.getTranslationText(translationId, globalIndex)
        if (!local.isNullOrBlank()) return@withContext local
        if (translationId == "en.sahih") return@withContext null
        val pack = catalogRepo.getPack(translationId) ?: return@withContext null
        if (!pack.url.contains("api.alquran.cloud/v1/quran/")) return@withContext null
        if (checkNetworkPermission() == NetworkCheckResult.OFFLINE) return@withContext null
        val text = runCatching {
            fetchAlQuranCloudSingleAyah(translationId, surahId, ayahNumber)
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: return@withContext null
        runCatching {
            downloadDao.insertTranslationAyahs(
                listOf(DownloadedTranslationAyahEntity(translationId, globalIndex, text))
            )
        }
        text
    }

    suspend fun isSurahDownloading(reciterId: String, surahId: Int): Boolean {
        val packId = audioPackId(reciterId, surahId)
        if (activeJobs[packId]?.isActive == true) return true
        val entity = downloadDao.get(DownloadKind.AUDIO.name, packId)
        return entity?.status == DownloadStatus.DOWNLOADING.name
    }

    suspend fun checkNetworkPermission(): NetworkCheckResult {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return NetworkCheckResult.OFFLINE
            val network = cm.activeNetwork ?: return NetworkCheckResult.OFFLINE
            val caps = cm.getNetworkCapabilities(network) ?: return NetworkCheckResult.OFFLINE
            val connected = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            if (!connected) return NetworkCheckResult.OFFLINE
            val allowMobile = prefs.settings.first().allowMobileDataDownloads
            val isWifiOrEthernet = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            if (!allowMobile && !isWifiOrEthernet) {
                NetworkCheckResult.WIFI_REQUIRED
            } else {
                NetworkCheckResult.OK
            }
        }.getOrElse { NetworkCheckResult.OFFLINE }
    }

    fun registerJob(packId: String, job: Job) {
        activeJobs[packId] = job
        job.invokeOnCompletion {
            activeJobs.remove(packId, job)
        }
    }

    fun startBatchDownload(
        reciter: Reciter,
        surahIds: List<Int>,
        onFailureMessage: (String) -> Unit = {}
    ): Job {
        val batchId = batchPackId(reciter.id)
        cancelSingleKeyInternal(batchId)
        cancelledIds.remove(batchId)
        for (sId in surahIds) {
            cancelledIds.remove(audioPackId(reciter.id, sId))
        }
        _activeBatchReciters.update { it + reciter.id }

        val job = downloadScope.launch {
            when (checkNetworkPermission()) {
                NetworkCheckResult.OFFLINE -> {
                    onFailureMessage("Connect to the internet to download this.")
                    return@launch
                }
                NetworkCheckResult.WIFI_REQUIRED -> {
                    onFailureMessage("Connect to Wi-Fi or allow mobile data in Settings.")
                    return@launch
                }
                NetworkCheckResult.OK -> Unit
            }
            val result = downloadSurahsBatch(reciter, surahIds)
            val err = result.exceptionOrNull()
            if (result.isFailure && err !is CancellationException && batchId !in cancelledIds) {
                onFailureMessage(err?.message?.takeIf { it.isNotBlank() } ?: "The download was incomplete. Try again.")
            }
        }
        registerJob(batchId, job)
        job.invokeOnCompletion {
            if (activeJobs[batchId] == null || activeJobs[batchId] === job) {
                _activeBatchReciters.update { it - reciter.id }
            }
        }
        return job
    }

    fun startSurahDownload(
        reciter: Reciter,
        surahId: Int,
        onFailureMessage: (String) -> Unit = {}
    ): Job {
        val packId = audioPackId(reciter.id, surahId)
        cancelledIds.remove(packId)
        cancelledIds.remove(batchPackId(reciter.id))
        val job = downloadScope.launch {
            when (checkNetworkPermission()) {
                NetworkCheckResult.OFFLINE -> {
                    onFailureMessage("Connect to the internet to download this.")
                    return@launch
                }
                NetworkCheckResult.WIFI_REQUIRED -> {
                    onFailureMessage("Connect to Wi-Fi or allow mobile data in Settings.")
                    return@launch
                }
                NetworkCheckResult.OK -> Unit
            }
            val res = downloadSurahAudio(reciter, surahId)
            val err = res.exceptionOrNull()
            if (res.isFailure && err !is CancellationException && packId !in cancelledIds) {
                onFailureMessage(err?.message?.takeIf { it.isNotBlank() } ?: "The download was incomplete. Try again.")
            }
        }
        registerJob(packId, job)
        return job
    }

    fun startTranslationPackDownload(
        pack: TranslationPack,
        onComplete: (Result<Unit>) -> Unit = {},
        onFailureMessage: (String) -> Unit = {}
    ): Job {
        cancelledIds.remove(pack.id)
        val job = downloadScope.launch {
            when (checkNetworkPermission()) {
                NetworkCheckResult.OFFLINE -> {
                    val msg = "Connect to the internet to download this."
                    onFailureMessage(msg)
                    onComplete(Result.failure(IllegalStateException(msg)))
                    return@launch
                }
                NetworkCheckResult.WIFI_REQUIRED -> {
                    val msg = "Connect to Wi-Fi or allow mobile data in Settings."
                    onFailureMessage(msg)
                    onComplete(Result.failure(IllegalStateException(msg)))
                    return@launch
                }
                NetworkCheckResult.OK -> Unit
            }
            val res = downloadTranslationPack(pack)
            val err = res.exceptionOrNull()
            if (err is CancellationException || pack.id in cancelledIds) {
                return@launch
            }
            if (res.isFailure) {
                onFailureMessage(err?.message?.takeIf { it.isNotBlank() } ?: "The download was incomplete. Try again.")
            }
            onComplete(res)
        }
        registerJob(pack.id, job)
        return job
    }

    fun startHdPagesDownload(
        script: com.example.data.prefs.ArabicScript = com.example.data.prefs.ArabicScript.UTHMANI,
        onFailureMessage: (String) -> Unit = {}
    ): Job {
        val packId = HdPageManager.packIdForScript(script)
        cancelledIds.remove(packId)
        val job = downloadScope.launch {
            if (script == com.example.data.prefs.ArabicScript.UTHMANI) {
                when (checkNetworkPermission()) {
                    NetworkCheckResult.OFFLINE -> {
                        onFailureMessage("Connect to the internet to download Ultra HD Uthmani pages.")
                        return@launch
                    }
                    NetworkCheckResult.WIFI_REQUIRED -> {
                        onFailureMessage("Connect to Wi-Fi or allow mobile data in Settings.")
                        return@launch
                    }
                    NetworkCheckResult.OK -> Unit
                }
            }
            val result = downloadAllHdPages(script)
            val err = result.exceptionOrNull()
            if (result.isFailure && err !is CancellationException && packId !in cancelledIds) {
                onFailureMessage(err?.message?.takeIf { it.isNotBlank() } ?: "The Ultra HD pages download was incomplete.")
            }
        }
        registerJob(packId, job)
        return job
    }

    private suspend fun downloadAllHdPages(script: com.example.data.prefs.ArabicScript): Result<Unit> = withContext(Dispatchers.IO) {
        val packId = HdPageManager.packIdForScript(script)
        val totalPages = com.example.data.quran.HdPageManager.totalPagesFor(script)
        val scriptLabel = when (script) {
            com.example.data.prefs.ArabicScript.INDOPAK -> "Indo-Pak 13-Line Mushaf"
            com.example.data.prefs.ArabicScript.IMLAEI -> "Imla'i HD Pages"
            com.example.data.prefs.ArabicScript.UTHMANI -> "Rasm Uthmani HD Pages (1920px)"
        }
        val title = "$scriptLabel ($totalPages Pages)"
        val destDir = hdPageManager.hdDirFor(script)
        try {
            val initialCount = hdPageManager.cachedCount(script)
            downloadDao.upsert(
                DownloadEntity(
                    kind = DownloadKind.HD_PAGES.name,
                    packId = packId,
                    title = title,
                    path = destDir.absolutePath,
                    sizeBytes = hdPageManager.cachedSizeBytes(script),
                    sha256 = "",
                    status = DownloadStatus.DOWNLOADING.name,
                    progressPercent = ((initialCount * 100) / totalPages).coerceIn(0, 99)
                )
            )
            var failed = 0
            if (script == com.example.data.prefs.ArabicScript.INDOPAK) {
                for (juz in 1..30) {
                    if (packId in cancelledIds || !currentCoroutineContext().isActive) {
                        throw CancellationException("Download cancelled")
                    }
                    val ok = hdPageManager.downloadIndoPakJuzBlocking(
                        juz = juz,
                        registerCall = { call ->
                            activeCalls.computeIfAbsent(packId) { CopyOnWriteArrayList() }.add(call)
                        },
                        unregisterCall = { call ->
                            activeCalls[packId]?.remove(call)
                        }
                    )
                    if (packId in cancelledIds || !currentCoroutineContext().isActive) {
                        throw CancellationException("Download cancelled")
                    }
                    if (ok && juz == 1) {
                        // Pre-render the opening pages so entry into Indo-Pak Mushaf is instantaneous
                        for (openPage in 1..3) {
                            hdPageManager.renderIndoPakPageFromPdfBlocking(openPage)
                        }
                    } else if (!ok) {
                        failed++
                    }
                    val countNow = hdPageManager.cachedCount(script)
                    val pct = ((countNow * 100) / totalPages).coerceIn(0, 99)
                    downloadDao.upsert(
                        DownloadEntity(
                            kind = DownloadKind.HD_PAGES.name,
                            packId = packId,
                            title = title,
                            path = destDir.absolutePath,
                            sizeBytes = hdPageManager.cachedSizeBytes(script),
                            sha256 = "",
                            status = DownloadStatus.DOWNLOADING.name,
                            progressPercent = pct
                        )
                    )
                }
            } else {
                val surahMap = if (script != com.example.data.prefs.ArabicScript.UTHMANI) {
                    quranRepo.getAllSurahs().associateBy { it.id }
                } else {
                    emptyMap()
                }
                if (script != com.example.data.prefs.ArabicScript.UTHMANI) {
                    // Best-effort prefetch script texts when online (1..604 in small chunks)
                    if (checkNetworkPermission() == NetworkCheckResult.OK) {
                        runCatching { prefetchScriptTextsForPages((1..24).toList()) }
                    }
                }
                for (pg in 1..HdPageManager.TOTAL_PAGES) {
                    if (packId in cancelledIds || !currentCoroutineContext().isActive) {
                        throw CancellationException("Download cancelled")
                    }
                    val ok = if (script == com.example.data.prefs.ArabicScript.UTHMANI) {
                        hdPageManager.downloadPageBlocking(
                            page = pg,
                            registerCall = { call ->
                                activeCalls.computeIfAbsent(packId) { CopyOnWriteArrayList() }.add(call)
                            },
                            unregisterCall = { call ->
                                activeCalls[packId]?.remove(call)
                            }
                        )
                    } else {
                        if (hdPageManager.cachedFileOrNull(pg, script) == null) {
                            if (checkNetworkPermission() == NetworkCheckResult.OK) {
                                runCatching { prefetchScriptTextsForPages(listOf(pg)) }
                            }
                            val ayahs = quranRepo.getAyahsOnPage(pg)
                            val cachedTexts = quranRepo.getScriptTextsForIndices(ayahs.map { it.globalIndex }, script)
                            hdPageManager.renderAndCacheScriptPageBlocking(
                                page = pg,
                                script = script,
                                ayahs = ayahs,
                                scriptTexts = cachedTexts,
                                surahMap = surahMap
                            )
                        } else {
                            true
                        }
                    }
                    if (packId in cancelledIds || !currentCoroutineContext().isActive) {
                        throw CancellationException("Download cancelled")
                    }
                    if (!ok) failed++
                    if (pg % 6 == 0 || pg == HdPageManager.TOTAL_PAGES) {
                        val pct = ((pg * 100) / totalPages).coerceIn(0, 99)
                        downloadDao.upsert(
                            DownloadEntity(
                                kind = DownloadKind.HD_PAGES.name,
                                packId = packId,
                                title = title,
                                path = destDir.absolutePath,
                                sizeBytes = hdPageManager.cachedSizeBytes(script),
                                sha256 = "",
                                status = DownloadStatus.DOWNLOADING.name,
                                progressPercent = pct
                            )
                        )
                    }
                }
            }
            val finalCount = hdPageManager.cachedCount(script)
            if (finalCount < totalPages) {
                downloadDao.upsert(
                    DownloadEntity(
                        kind = DownloadKind.HD_PAGES.name,
                        packId = packId,
                        title = title,
                        path = destDir.absolutePath,
                        sizeBytes = hdPageManager.cachedSizeBytes(script),
                        sha256 = "",
                        status = DownloadStatus.PAUSED.name,
                        progressPercent = ((finalCount * 100) / totalPages).coerceIn(0, 99)
                    )
                )
                return@withContext Result.failure(IllegalStateException("Prepared $finalCount/$totalPages pages ($failed failed)."))
            }
            downloadDao.upsert(
                DownloadEntity(
                    kind = DownloadKind.HD_PAGES.name,
                    packId = packId,
                    title = title,
                    path = destDir.absolutePath,
                    sizeBytes = hdPageManager.cachedSizeBytes(script),
                    sha256 = "",
                    status = DownloadStatus.COMPLETED.name,
                    progressPercent = 100
                )
            )
            Result.success(Unit)
        } catch (ce: CancellationException) {
            withContext(NonCancellable) {
                val count = hdPageManager.cachedCount(script)
                if (count > 0) {
                    downloadDao.upsert(
                        DownloadEntity(
                            kind = DownloadKind.HD_PAGES.name,
                            packId = packId,
                            title = title,
                            path = destDir.absolutePath,
                            sizeBytes = hdPageManager.cachedSizeBytes(script),
                            sha256 = "",
                            status = DownloadStatus.PAUSED.name,
                            progressPercent = ((count * 100) / totalPages).coerceIn(0, 99)
                        )
                    )
                } else {
                    downloadDao.delete(DownloadKind.HD_PAGES.name, packId)
                }
            }
            Result.failure(ce)
        } catch (t: Throwable) {
            downloadDao.upsert(
                DownloadEntity(
                    kind = DownloadKind.HD_PAGES.name,
                    packId = packId,
                    title = title,
                    path = destDir.absolutePath,
                    sizeBytes = hdPageManager.cachedSizeBytes(script),
                    sha256 = "",
                    status = DownloadStatus.FAILED.name,
                    progressPercent = ((hdPageManager.cachedCount(script) * 100) / HdPageManager.TOTAL_PAGES).coerceIn(0, 99)
                )
            )
            Result.failure(t)
        }
    }

    suspend fun deleteHdPagesPack(
        script: com.example.data.prefs.ArabicScript = com.example.data.prefs.ArabicScript.UTHMANI
    ) = withContext(Dispatchers.IO) {
        val packId = HdPageManager.packIdForScript(script)
        cancelDownload(packId)
        hdPageManager.clearScript(script)
        downloadDao.delete(DownloadKind.HD_PAGES.name, packId)
    }

    fun resumeOrRetryDownload(
        item: DownloadEntity,
        onFailureMessage: (String) -> Unit = {}
    ) {
        val hdScript = HdPageManager.scriptForPackId(item.packId)
        if (item.kind == DownloadKind.HD_PAGES.name || hdScript != null) {
            startHdPagesDownload(hdScript ?: com.example.data.prefs.ArabicScript.UTHMANI, onFailureMessage)
        } else if (item.kind == DownloadKind.AUDIO.name) {
            val parts = item.packId.split(":")
            val reciterId = parts.getOrNull(0)
            val surahId = parts.getOrNull(1)?.toIntOrNull()
            if (reciterId != null && surahId != null) {
                val reciter = catalogRepo.getReciter(reciterId)
                startSurahDownload(reciter, surahId, onFailureMessage)
            } else {
                onFailureMessage("Invalid download item.")
            }
        } else {
            val pack = catalogRepo.getPack(item.packId)
            if (pack != null) {
                startTranslationPackDownload(pack, onFailureMessage = onFailureMessage)
            } else {
                onFailureMessage("Pack not found.")
            }
        }
    }

    fun cancelDownload(packId: String) {
        val hadActiveJob = activeJobs.containsKey(packId)
        cancelSingleKeyInternal(packId)

        if (packId.startsWith("batch:")) {
            val reciterId = packId.removePrefix("batch:")
            _activeBatchReciters.update { it - reciterId }
            val childPrefix = "$reciterId:"
            val childKeys = (activeJobs.keys + activeCalls.keys).filter { it.startsWith(childPrefix) }
            childKeys.forEach { cancelSingleKeyInternal(it) }
            // Ensure any orphaned Room DOWNLOADING rows for this reciter also settle immediately
            downloadScope.launch(NonCancellable) {
                val allAudio = downloadDao.getAll().filter {
                    it.kind == DownloadKind.AUDIO.name &&
                        it.packId.startsWith(childPrefix) &&
                        it.status == DownloadStatus.DOWNLOADING.name
                }
                for (row in allAudio) {
                    if (activeJobs[row.packId]?.isActive != true) {
                        settleCancelledAudioRow(row.packId, row.title)
                    }
                }
            }
        } else if (packId.contains(":")) {
            val reciterId = packId.substringBefore(":")
            val batchId = batchPackId(reciterId)
            _activeBatchReciters.update { it - reciterId }
            cancelSingleKeyInternal(batchId)
            if (!hadActiveJob) {
                downloadScope.launch(NonCancellable) {
                    val existing = downloadDao.get(DownloadKind.AUDIO.name, packId)
                    if (existing?.status == DownloadStatus.DOWNLOADING.name) {
                        settleCancelledAudioRow(packId, existing.title)
                    }
                }
            }
        } else if (!hadActiveJob) {
            downloadScope.launch(NonCancellable) {
                downloadDao.get(DownloadKind.TRANSLATION.name, packId)?.let {
                    if (it.status == DownloadStatus.DOWNLOADING.name) {
                        downloadDao.deleteTranslationPack(packId)
                        downloadDao.delete(DownloadKind.TRANSLATION.name, packId)
                    }
                }
                downloadDao.get(DownloadKind.TAFSIR.name, packId)?.let {
                    if (it.status == DownloadStatus.DOWNLOADING.name) {
                        downloadDao.deleteTranslationPack(packId)
                        downloadDao.delete(DownloadKind.TAFSIR.name, packId)
                    }
                }
                downloadDao.get(DownloadKind.HD_PAGES.name, packId)?.let {
                    if (it.status == DownloadStatus.DOWNLOADING.name) {
                        val count = hdPageManager.cachedCount()
                        if (count > 0) {
                            downloadDao.upsert(
                                it.copy(
                                    status = DownloadStatus.PAUSED.name,
                                    sizeBytes = hdPageManager.cachedSizeBytes(),
                                    progressPercent = ((count * 100) / HdPageManager.TOTAL_PAGES).coerceIn(0, 99)
                                )
                            )
                        } else {
                            downloadDao.delete(DownloadKind.HD_PAGES.name, packId)
                        }
                    }
                }
            }
        }
    }

    private fun cancelSingleKeyInternal(key: String) {
        cancelledIds.add(key)
        activeCalls.remove(key)?.forEach { call ->
            runCatching { call.cancel() }
        }
        activeJobs.remove(key)?.cancel()
    }

    private suspend fun settleCancelledAudioRow(packId: String, title: String) {
        val parts = packId.split(":")
        val reciterId = parts.getOrNull(0) ?: return
        val surahId = parts.getOrNull(1)?.toIntOrNull() ?: return
        val surah = quranRepo.getSurah(surahId)
        val dir = audioSurahDir(reciterId, surahId)
        dir.listFiles { f -> f.name.endsWith(".part") }?.forEach { it.delete() }
        val completedFiles = dir.listFiles { f -> f.isFile && f.extension == "mp3" && f.length() > 0L } ?: emptyArray()
        val partialBytes = completedFiles.sumOf { it.length() }
        if (partialBytes > 0L && surah != null) {
            val pct = ((completedFiles.size * 100) / surah.ayahCount).coerceIn(0, 99)
            downloadDao.upsert(
                DownloadEntity(
                    kind = DownloadKind.AUDIO.name,
                    packId = packId,
                    title = title,
                    path = dir.absolutePath,
                    sizeBytes = partialBytes,
                    sha256 = "",
                    status = DownloadStatus.PAUSED.name,
                    progressPercent = pct
                )
            )
        } else {
            dir.deleteRecursively()
            downloadDao.delete(DownloadKind.AUDIO.name, packId)
        }
    }

    private suspend fun <T> executeTrackedCall(
        trackKeys: List<String>,
        request: Request,
        block: (Response) -> T
    ): T {
        if (trackKeys.any { it in cancelledIds } || !currentCoroutineContext().isActive) {
            throw CancellationException("Download cancelled")
        }
        val call = client.newCall(request)
        for (key in trackKeys) {
            activeCalls.computeIfAbsent(key) { CopyOnWriteArrayList() }.add(call)
        }
        if (trackKeys.any { it in cancelledIds } || !currentCoroutineContext().isActive) {
            runCatching { call.cancel() }
            for (key in trackKeys) {
                activeCalls[key]?.remove(call)
            }
            throw CancellationException("Download cancelled")
        }
        return try {
            call.execute().use { resp ->
                if (trackKeys.any { it in cancelledIds } || !currentCoroutineContext().isActive) {
                    throw CancellationException("Download cancelled")
                }
                block(resp)
            }
        } finally {
            for (key in trackKeys) {
                activeCalls[key]?.remove(call)
            }
        }
    }

    suspend fun downloadSurahsBatch(reciter: Reciter, surahIds: List<Int>): Result<Int> = withContext(Dispatchers.IO) {
        val batchKey = batchPackId(reciter.id)
        var downloadedCount = 0
        try {
            for (surahId in surahIds) {
                currentCoroutineContext().ensureActive()
                if (batchKey in cancelledIds) {
                    throw CancellationException("Batch download cancelled")
                }
                if (isSurahDownloaded(reciter.id, surahId)) {
                    downloadedCount++
                    continue
                }
                val check = checkNetworkPermission()
                if (check != NetworkCheckResult.OK) {
                    val msg = if (check == NetworkCheckResult.WIFI_REQUIRED) {
                        "Connect to Wi-Fi or allow mobile data in Settings."
                    } else {
                        "Connect to the internet to continue downloading."
                    }
                    return@withContext Result.failure(IllegalStateException(msg))
                }
                val surahPackId = audioPackId(reciter.id, surahId)
                cancelledIds.remove(surahPackId)
                val res = downloadSurahAudio(reciter, surahId, batchKey = batchKey)
                val err = res.exceptionOrNull()
                if (err is CancellationException || batchKey in cancelledIds || surahPackId in cancelledIds) {
                    throw (err as? CancellationException) ?: CancellationException("Batch download cancelled")
                }
                if (res.isFailure) {
                    return@withContext Result.failure(
                        err ?: IllegalStateException("Download interrupted.")
                    )
                }
                downloadedCount++
            }
            Result.success(downloadedCount)
        } catch (ce: CancellationException) {
            _activeBatchReciters.update { it - reciter.id }
            throw ce
        }
    }

    suspend fun downloadSurahAudio(
        reciter: Reciter,
        surahId: Int,
        batchKey: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val packId = audioPackId(reciter.id, surahId)
        val trackKeys = listOfNotNull(packId, batchKey)
        if (isSurahDownloaded(reciter.id, surahId)) {
            return@withContext Result.success(Unit)
        }
        val existing = downloadDao.get(DownloadKind.AUDIO.name, packId)
        if (existing?.status == DownloadStatus.DOWNLOADING.name && activeJobs[packId]?.isActive == true) {
            return@withContext Result.success(Unit)
        }

        val surah = quranRepo.getSurah(surahId) ?: return@withContext Result.failure(IllegalArgumentException("Surah not found"))
        val dir = audioSurahDir(reciter.id, surahId)
        dir.mkdirs()

        var totalBytes = 0L
        val title = "${surah.nameTransliteration} • ${reciter.nameEnglish}"

        try {
            if (trackKeys.any { it in cancelledIds } || !currentCoroutineContext().isActive) {
                throw CancellationException("Download cancelled")
            }

            downloadDao.upsert(
                DownloadEntity(
                    kind = DownloadKind.AUDIO.name,
                    packId = packId,
                    title = title,
                    path = dir.absolutePath,
                    sizeBytes = 0L,
                    sha256 = "",
                    status = DownloadStatus.DOWNLOADING.name,
                    progressPercent = 0
                )
            )

            val manifestBuilder = StringBuilder()
            for (ayahNum in 1..surah.ayahCount) {
                currentCoroutineContext().ensureActive()
                if (trackKeys.any { it in cancelledIds }) {
                    throw CancellationException("Download cancelled")
                }

                val targetFile = audioAyahFile(reciter.id, surahId, ayahNum)
                val partFile = File(dir, "$ayahNum.mp3.part")
                val url = reciter.ayahAudioUrl(surahId, ayahNum)

                downloadWithResume(url, partFile, targetFile, trackKeys)
                val hash = Sha256Verifier.sha256(targetFile)
                if (targetFile.length() <= 0L || hash.isEmpty()) {
                    throw IllegalStateException("The download was incomplete. Try again.")
                }
                manifestBuilder.append(ayahNum).append(':').append(hash).append('\n')
                totalBytes += targetFile.length()

                val percent = ((ayahNum * 100) / surah.ayahCount).coerceIn(1, 99)
                downloadDao.upsert(
                    DownloadEntity(
                        kind = DownloadKind.AUDIO.name,
                        packId = packId,
                        title = title,
                        path = dir.absolutePath,
                        sizeBytes = totalBytes,
                        sha256 = "",
                        status = DownloadStatus.DOWNLOADING.name,
                        progressPercent = percent
                    )
                )
            }

            val manifestFile = File(dir, "manifest.sha256")
            manifestFile.writeText(manifestBuilder.toString())
            val manifestHash = Sha256Verifier.sha256(manifestFile)

            downloadDao.upsert(
                DownloadEntity(
                    kind = DownloadKind.AUDIO.name,
                    packId = packId,
                    title = title,
                    path = dir.absolutePath,
                    sizeBytes = totalBytes,
                    sha256 = manifestHash,
                    status = DownloadStatus.COMPLETED.name,
                    progressPercent = 100
                )
            )
            Result.success(Unit)
        } catch (t: Throwable) {
            val isCancel = t is CancellationException ||
                trackKeys.any { it in cancelledIds } ||
                !currentCoroutineContext().isActive
            withContext(NonCancellable) {
                dir.listFiles { f -> f.name.endsWith(".part") }?.forEach { it.delete() }
                if (isCancel) {
                    settleCancelledAudioRow(packId, title)
                } else {
                    val completedFiles = dir.listFiles { f -> f.isFile && f.extension == "mp3" && f.length() > 0L } ?: emptyArray()
                    val partialBytes = completedFiles.sumOf { it.length() }
                    if (partialBytes > 0L) {
                        val partialPct = ((completedFiles.size * 100) / surah.ayahCount).coerceIn(0, 99)
                        downloadDao.upsert(
                            DownloadEntity(
                                kind = DownloadKind.AUDIO.name,
                                packId = packId,
                                title = title,
                                path = dir.absolutePath,
                                sizeBytes = partialBytes,
                                sha256 = "",
                                status = DownloadStatus.PAUSED.name,
                                progressPercent = partialPct
                            )
                        )
                    } else {
                        dir.deleteRecursively()
                        downloadDao.upsert(
                            DownloadEntity(
                                kind = DownloadKind.AUDIO.name,
                                packId = packId,
                                title = title,
                                path = dir.absolutePath,
                                sizeBytes = 0L,
                                sha256 = "",
                                status = DownloadStatus.FAILED.name,
                                progressPercent = 0
                            )
                        )
                    }
                }
            }
            if (isCancel) {
                throw (t as? CancellationException) ?: CancellationException("Download cancelled", t)
            }
            Result.failure(t)
        } finally {
            activeCalls.remove(packId)
        }
    }

    private suspend fun downloadWithResume(
        url: String,
        partFile: File,
        targetFile: File,
        trackKeys: List<String>
    ) {
        if (targetFile.exists() && targetFile.length() > 0L) return

        val existingBytes = if (partFile.exists()) partFile.length() else 0L
        val reqBuilder = Request.Builder().url(url).header("User-Agent", "QuranApp/1.0")
        if (existingBytes > 0L) {
            reqBuilder.header("Range", "bytes=$existingBytes-")
        }

        val ctx = currentCoroutineContext()
        executeTrackedCall(trackKeys, reqBuilder.build()) { resp ->
            if (!resp.isSuccessful && resp.code != 206) {
                throw IllegalStateException("HTTP ${resp.code}")
            }
            val body = resp.body ?: throw IllegalStateException("Empty body")
            val append = resp.code == 206 && existingBytes > 0L
            FileOutputStream(partFile, append).use { fos ->
                body.byteStream().use { input ->
                    val buf = ByteArray(8192)
                    while (true) {
                        if (trackKeys.any { it in cancelledIds } || !ctx.isActive) {
                            throw CancellationException("Download cancelled")
                        }
                        val read = input.read(buf)
                        if (read <= 0) break
                        fos.write(buf, 0, read)
                    }
                }
            }
        }
        if (trackKeys.any { it in cancelledIds } || !ctx.isActive) {
            partFile.delete()
            throw CancellationException("Download cancelled")
        }
        if (!partFile.renameTo(targetFile)) {
            partFile.copyTo(targetFile, overwrite = true)
            partFile.delete()
        }
    }

    suspend fun deleteAudioPack(packId: String) = withContext(Dispatchers.IO) {
        cancelDownload(packId)
        val parts = packId.split(":")
        if (parts.size == 2) {
            val reciterId = parts[0]
            val surahId = parts[1].toIntOrNull()
            if (surahId != null) {
                audioSurahDir(reciterId, surahId).deleteRecursively()
            }
        }
        downloadDao.delete(DownloadKind.AUDIO.name, packId)
    }

    suspend fun clearAllAudioCache() = withContext(Dispatchers.IO) {
        activeJobs.keys.filter { it.contains(":") }.forEach { cancelDownload(it) }
        File(context.filesDir, "audio").deleteRecursively()
        downloadDao.deleteAllOfKind(DownloadKind.AUDIO.name)
    }

    suspend fun downloadTranslationPack(pack: TranslationPack): Result<Unit> = withContext(Dispatchers.IO) {
        val kind = if (pack.kind == "TAFSIR") DownloadKind.TAFSIR.name else DownloadKind.TRANSLATION.name
        val packTitle = "${pack.name} (${pack.language})"
        val existing = downloadDao.get(kind, pack.id)
        if (pack.bundled || existing?.status == DownloadStatus.COMPLETED.name) {
            return@withContext Result.success(Unit)
        }
        if (existing?.status == DownloadStatus.DOWNLOADING.name && activeJobs[pack.id]?.isActive == true) {
            return@withContext Result.success(Unit)
        }
        val trackKeys = listOf(pack.id)

        try {
            if (pack.id in cancelledIds || !currentCoroutineContext().isActive) {
                throw CancellationException("Download cancelled")
            }

            downloadDao.upsert(
                DownloadEntity(
                    kind = kind,
                    packId = pack.id,
                    title = packTitle,
                    path = "db:${pack.id}",
                    sizeBytes = 0L,
                    sha256 = "",
                    status = DownloadStatus.DOWNLOADING.name,
                    progressPercent = 1
                )
            )

            val surahs = quranRepo.getAllSurahs()
            val surahOffsets = HashMap<Int, Int>(114)
            var running = 0
            for (s in surahs) {
                surahOffsets[s.id] = running
                running += s.ayahCount
            }

            var totalBytes = 0L
            var finalSha = ""

            when {
                pack.url.contains("api.quran.com/api/v4/") && pack.url.contains("/tafsirs/") -> {
                    val baseUrl = pack.url.substringBefore("?").trimEnd('/')
                    val (rowsCount, bytesCount) = downloadSurahTafsirsInWaves(
                        packId = pack.id,
                        packTitle = packTitle,
                        kind = kind,
                        baseUrl = baseUrl,
                        surahOffsets = surahOffsets
                    )
                    if (rowsCount == 0) {
                        throw IllegalStateException("No tafsir entries returned by server.")
                    }
                    totalBytes = bytesCount
                    finalSha = "qurancom:${pack.id}:$rowsCount"
                }

                pack.url.contains("api.alquran.cloud/v1/quran/") -> {
                    val req = Request.Builder()
                        .url(pack.url)
                        .header("User-Agent", "QuranApp/1.0")
                        .header("Accept", "application/json")
                        .build()
                    val bodyResult = runCatching {
                        executeTrackedCall(trackKeys, req) { resp ->
                            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                            resp.body?.bytes() ?: throw IllegalStateException("Empty response")
                        }
                    }
                    if (bodyResult.isFailure && pack.kind == "TAFSIR") {
                        val fallbackId = quranComTafsirId(pack.id)
                        if (fallbackId != null) {
                            val fallbackBase = "https://api.quran.com/api/v4/tafsirs/$fallbackId"
                            val (rowsCount, bytesCount) = downloadSurahTafsirsInWaves(
                                packId = pack.id,
                                packTitle = packTitle,
                                kind = kind,
                                baseUrl = fallbackBase,
                                surahOffsets = surahOffsets
                            )
                            if (rowsCount == 0) {
                                throw IllegalStateException("No tafsir entries returned by server.")
                            }
                            totalBytes = bytesCount
                            finalSha = "fallback:${pack.id}:$rowsCount"
                        } else {
                            throw bodyResult.exceptionOrNull()!!
                        }
                    } else {
                        val bodyBytes = bodyResult.getOrThrow()
                        currentCoroutineContext().ensureActive()
                        totalBytes = bodyBytes.size.toLong()
                        downloadDao.upsert(
                            DownloadEntity(
                                kind = kind,
                                packId = pack.id,
                                title = packTitle,
                                path = "db:${pack.id}",
                                sizeBytes = totalBytes,
                                sha256 = "",
                                status = DownloadStatus.DOWNLOADING.name,
                                progressPercent = 55
                            )
                        )

                        val tmpFile = File(context.cacheDir, "${pack.id}.pack")
                        tmpFile.writeBytes(bodyBytes)
                        finalSha = Sha256Verifier.sha256(tmpFile)
                        tmpFile.delete()

                        val root = JSONObject(bodyBytes.toString(Charsets.UTF_8))
                        val data = root.getJSONObject("data")
                        val surahsArr = data.getJSONArray("surahs")
                        val rows = ArrayList<DownloadedTranslationAyahEntity>(6236)
                        for (i in 0 until surahsArr.length()) {
                            currentCoroutineContext().ensureActive()
                            val sObj = surahsArr.getJSONObject(i)
                            val sId = sObj.getInt("number")
                            val offset = surahOffsets[sId]
                            val ayahsArr = sObj.getJSONArray("ayahs")
                            for (j in 0 until ayahsArr.length()) {
                                val aObj = ayahsArr.getJSONObject(j)
                                val numInSurah = aObj.optInt("numberInSurah", j + 1)
                                val globalIdx = aObj.optInt("number", 0).takeIf { it in 1..6236 }
                                    ?: (offset?.plus(numInSurah) ?: 0)
                                val text = stripHtmlCleanly(aObj.optString("text", ""))
                                if (globalIdx in 1..6236 && text.isNotBlank()) {
                                    rows.add(
                                        DownloadedTranslationAyahEntity(
                                            translationId = pack.id,
                                            ayahGlobalIndex = globalIdx,
                                            text = text
                                        )
                                    )
                                }
                            }
                        }
                        if (rows.isEmpty()) {
                            throw IllegalStateException("The download was incomplete. Try again.")
                        }
                        downloadDao.upsert(
                            DownloadEntity(
                                kind = kind,
                                packId = pack.id,
                                title = packTitle,
                                path = "db:${pack.id}",
                                sizeBytes = totalBytes,
                                sha256 = finalSha,
                                status = DownloadStatus.DOWNLOADING.name,
                                progressPercent = 85
                            )
                        )
                        downloadDao.insertTranslationAyahs(rows)
                    }
                }

                else -> {
                    val request = Request.Builder().url(pack.url).header("User-Agent", "QuranApp/1.0").build()
                    val bodyBytes = executeTrackedCall(trackKeys, request) { resp ->
                        if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                        resp.body?.bytes() ?: throw IllegalStateException("Empty response")
                    }
                    currentCoroutineContext().ensureActive()
                    totalBytes = bodyBytes.size.toLong()
                    downloadDao.upsert(
                        DownloadEntity(
                            kind = kind,
                            packId = pack.id,
                            title = packTitle,
                            path = "db:${pack.id}",
                            sizeBytes = totalBytes,
                            sha256 = "",
                            status = DownloadStatus.DOWNLOADING.name,
                            progressPercent = 55
                        )
                    )
                    val tmpFile = File(context.cacheDir, "${pack.id}.pack")
                    tmpFile.writeBytes(bodyBytes)
                    finalSha = Sha256Verifier.sha256(tmpFile)

                    val rows = ArrayList<DownloadedTranslationAyahEntity>(6236)
                    tmpFile.forEachLine(Charsets.UTF_8) { line ->
                        val trimmed = line.trim()
                        if (trimmed.isNotEmpty() && !trimmed.startsWith("#")) {
                            val parts = trimmed.split("|", limit = 3)
                            if (parts.size == 3) {
                                val sId = parts[0].toIntOrNull()
                                val aNum = parts[1].toIntOrNull()
                                if (sId != null && aNum != null) {
                                    val offset = surahOffsets[sId]
                                    if (offset != null) {
                                        rows.add(
                                            DownloadedTranslationAyahEntity(
                                                translationId = pack.id,
                                                ayahGlobalIndex = offset + aNum,
                                                text = parts[2]
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                    tmpFile.delete()
                    if (rows.isEmpty()) {
                        throw IllegalStateException("The download was incomplete. Try again.")
                    }
                    downloadDao.insertTranslationAyahs(rows)
                }
            }

            if (pack.id in cancelledIds || !currentCoroutineContext().isActive) {
                throw CancellationException("Download cancelled")
            }

            downloadDao.upsert(
                DownloadEntity(
                    kind = kind,
                    packId = pack.id,
                    title = packTitle,
                    path = "db:${pack.id}",
                    sizeBytes = totalBytes,
                    sha256 = finalSha,
                    status = DownloadStatus.COMPLETED.name,
                    progressPercent = 100
                )
            )
            Result.success(Unit)
        } catch (t: Throwable) {
            val isCancel = t is CancellationException ||
                pack.id in cancelledIds ||
                !currentCoroutineContext().isActive
            withContext(NonCancellable) {
                File(context.cacheDir, "${pack.id}.pack").delete()
                if (isCancel) {
                    downloadDao.deleteTranslationPack(pack.id)
                    downloadDao.delete(kind, pack.id)
                } else {
                    downloadDao.upsert(
                        DownloadEntity(
                            kind = kind,
                            packId = pack.id,
                            title = packTitle,
                            path = "db:${pack.id}",
                            sizeBytes = 0L,
                            sha256 = "",
                            status = DownloadStatus.FAILED.name,
                            progressPercent = 0
                        )
                    )
                }
            }
            if (isCancel) {
                throw (t as? CancellationException) ?: CancellationException("Download cancelled", t)
            }
            Result.failure(t)
        } finally {
            activeCalls.remove(pack.id)
        }
    }

    private suspend fun downloadSurahTafsirsInWaves(
        packId: String,
        packTitle: String,
        kind: String,
        baseUrl: String,
        surahOffsets: Map<Int, Int>
    ): Pair<Int, Long> {
        val completedSurahs = java.util.concurrent.atomic.AtomicInteger(0)
        val totalBytesAtomic = java.util.concurrent.atomic.AtomicLong(0L)
        val totalRowsAtomic = java.util.concurrent.atomic.AtomicInteger(0)

        for (wave in (1..114).chunked(6)) {
            currentCoroutineContext().ensureActive()
            if (packId in cancelledIds) throw CancellationException("Download cancelled")
            coroutineScope {
                val waveResults = wave.map { surahId ->
                    async {
                        fetchSurahTafsirWithFallback(
                            baseUrl = baseUrl,
                            packId = packId,
                            surahId = surahId,
                            surahOffsets = surahOffsets
                        )
                    }
                }
                val waveRows = ArrayList<DownloadedTranslationAyahEntity>()
                for (deferred in waveResults) {
                    val (rowsForSurah, bytesForSurah) = deferred.await()
                    waveRows.addAll(rowsForSurah)
                    totalBytesAtomic.addAndGet(bytesForSurah)
                }
                if (packId in cancelledIds) throw CancellationException("Download cancelled")
                if (waveRows.isNotEmpty()) {
                    downloadDao.insertTranslationAyahs(waveRows)
                    totalRowsAtomic.addAndGet(waveRows.size)
                }
                val done = completedSurahs.addAndGet(wave.size)
                val pct = ((done * 97) / 114).coerceIn(2, 97)
                downloadDao.upsert(
                    DownloadEntity(
                        kind = kind,
                        packId = packId,
                        title = packTitle,
                        path = "db:$packId",
                        sizeBytes = totalBytesAtomic.get(),
                        sha256 = "",
                        status = DownloadStatus.DOWNLOADING.name,
                        progressPercent = pct
                    )
                )
            }
        }
        return totalRowsAtomic.get() to totalBytesAtomic.get()
    }

    private suspend fun fetchSurahTafsirWithFallback(
        baseUrl: String,
        packId: String,
        surahId: Int,
        surahOffsets: Map<Int, Int>
    ): Pair<List<DownloadedTranslationAyahEntity>, Long> {
        val primary = runCatching {
            fetchQuranComSurahTafsir(
                baseUrl = baseUrl,
                packId = packId,
                surahId = surahId,
                surahOffsets = surahOffsets
            )
        }
        if (primary.isSuccess) {
            val result = primary.getOrThrow()
            if (result.first.isNotEmpty()) return result
        }
        val slug = spa5kTafsirSlug(packId)
        if (slug != null) {
            return fetchSpa5kSurahTafsir(
                slug = slug,
                packId = packId,
                surahId = surahId,
                surahOffsets = surahOffsets
            )
        }
        return primary.getOrThrow()
    }

    private suspend fun fetchSpa5kSurahTafsir(
        slug: String,
        packId: String,
        surahId: Int,
        surahOffsets: Map<Int, Int>
    ): Pair<List<DownloadedTranslationAyahEntity>, Long> {
        currentCoroutineContext().ensureActive()
        if (packId in cancelledIds) throw CancellationException("Download cancelled")
        val url = buildSpa5kTafsirSurahUrl(slug, surahId)
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "QuranApp/1.0")
            .header("Accept", "application/json")
            .build()
        val bodyStr = executeTrackedCall(listOf(packId), req) { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            resp.body?.string() ?: throw IllegalStateException("Empty response")
        }
        val rows = parseSpa5kSurahTafsirJson(bodyStr, packId, surahId, surahOffsets)
        return rows to bodyStr.toByteArray(Charsets.UTF_8).size.toLong()
    }

    private suspend fun fetchQuranComSurahTafsir(
        baseUrl: String,
        packId: String,
        surahId: Int,
        surahOffsets: Map<Int, Int>
    ): Pair<List<DownloadedTranslationAyahEntity>, Long> {
        val rows = ArrayList<DownloadedTranslationAyahEntity>()
        var bytesCount = 0L
        var page = 1
        while (true) {
            currentCoroutineContext().ensureActive()
            if (packId in cancelledIds) throw CancellationException("Download cancelled")
            val pagedUrl = buildQuranComTafsirPageUrl(baseUrl, surahId, page)
            val req = Request.Builder()
                .url(pagedUrl)
                .header("User-Agent", "QuranApp/1.0")
                .header("Accept", "application/json")
                .build()
            val bodyStr = executeTrackedCall(listOf(packId), req) { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                resp.body?.string() ?: throw IllegalStateException("Empty response")
            }
            bytesCount += bodyStr.toByteArray(Charsets.UTF_8).size
            val root = JSONObject(bodyStr)
            val arr = root.optJSONArray("tafsirs") ?: break
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                val rawHtml = item.optString("text", "")
                if (rawHtml.isBlank()) continue
                val cleanText = stripHtmlCleanly(rawHtml)
                if (cleanText.isBlank()) continue

                var sId = item.optInt("chapter_id", 0)
                var aNum = item.optInt("verse_number", 0)
                if (sId <= 0 || aNum <= 0) {
                    val vk = item.optString("verse_key", "").split(":")
                    if (vk.size == 2) {
                        sId = vk[0].toIntOrNull() ?: 0
                        aNum = vk[1].toIntOrNull() ?: 0
                    }
                }
                if (sId > 0 && aNum > 0) {
                    val offset = surahOffsets[sId]
                    if (offset != null) {
                        rows.add(
                            DownloadedTranslationAyahEntity(
                                translationId = packId,
                                ayahGlobalIndex = offset + aNum,
                                text = cleanText
                            )
                        )
                    }
                }
            }
            val pagination = root.optJSONObject("pagination") ?: break
            if (pagination.isNull("next_page")) break
            val nextPage = pagination.optInt("next_page", -1)
            if (nextPage <= page) break
            page = nextPage
        }
        return rows to bytesCount
    }

    /**
     * Loads a single ayah's Tafsir from local Room cache if available;
     * otherwise fetches it on-demand and caches it in Room.
     */
    suspend fun fetchOrLoadTafsirForAyah(
        pack: TranslationPack,
        surahId: Int,
        ayahNumber: Int,
        globalIndex: Int
    ): Result<String> = withContext(Dispatchers.IO) {
        val local = downloadDao.getDownloadedTranslationForAyah(pack.id, globalIndex)
        if (!local.isNullOrBlank()) {
            return@withContext Result.success(local)
        }

        try {
            val cleaned = if (pack.url.contains("api.alquran.cloud/v1/quran/")) {
                runCatching {
                    fetchAlQuranCloudSingleAyah(pack.id, surahId, ayahNumber)
                }.getOrElse { primaryErr ->
                    val slug = spa5kTafsirSlug(pack.id)
                    val qcId = quranComTafsirId(pack.id)
                    when {
                        slug != null -> runCatching { fetchSpa5kSingleAyah(slug, surahId, ayahNumber) }
                            .getOrElse { if (qcId != null) fetchQuranComSingleAyah(qcId, surahId, ayahNumber) else throw primaryErr }
                        qcId != null -> fetchQuranComSingleAyah(qcId, surahId, ayahNumber)
                        else -> throw primaryErr
                    }
                }
            } else {
                val slugOrId = quranComTafsirId(pack.id)
                    ?: return@withContext Result.failure(IllegalStateException("Offline pack not installed."))
                runCatching {
                    fetchQuranComSingleAyah(slugOrId, surahId, ayahNumber)
                }.getOrElse { primaryErr ->
                    val cdnSlug = spa5kTafsirSlug(pack.id)
                    if (cdnSlug != null) {
                        runCatching { fetchSpa5kSingleAyah(cdnSlug, surahId, ayahNumber) }
                            .getOrElse {
                                if (pack.id == "ar.muyassar" || pack.id == "ar.jalalayn") {
                                    fetchAlQuranCloudSingleAyah(pack.id, surahId, ayahNumber)
                                } else {
                                    throw primaryErr
                                }
                            }
                    } else if (pack.id == "ar.muyassar" || pack.id == "ar.jalalayn") {
                        fetchAlQuranCloudSingleAyah(pack.id, surahId, ayahNumber)
                    } else {
                        throw primaryErr
                    }
                }
            }

            downloadDao.insertTranslationAyahs(
                listOf(
                    DownloadedTranslationAyahEntity(
                        translationId = pack.id,
                        ayahGlobalIndex = globalIndex,
                        text = cleaned
                    )
                )
            )
            Result.success(cleaned)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun fetchQuranComSingleAyah(slugOrId: String, surahId: Int, ayahNumber: Int): String {
        val url = "https://api.quran.com/api/v4/tafsirs/$slugOrId/by_ayah/$surahId:$ayahNumber"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "QuranApp/1.0")
            .header("Accept", "application/json")
            .build()
        val bodyStr = client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            resp.body?.string() ?: throw IllegalStateException("Empty response")
        }
        val root = JSONObject(bodyStr)
        val tafsirObj = root.optJSONObject("tafsir")
            ?: root.optJSONArray("tafsirs")?.optJSONObject(0)
            ?: throw IllegalStateException("No tafsir text found")
        val rawText = tafsirObj.optString("text", "")
        val cleaned = stripHtmlCleanly(rawText)
        if (cleaned.isBlank()) throw IllegalStateException("Empty tafsir")
        return cleaned
    }

    private fun fetchSpa5kSingleAyah(slug: String, surahId: Int, ayahNumber: Int): String {
        val url = "https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@latest/tafsir/$slug/$surahId/$ayahNumber.json"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "QuranApp/1.0")
            .header("Accept", "application/json")
            .build()
        val bodyStr = client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            resp.body?.string() ?: throw IllegalStateException("Empty response")
        }
        val root = JSONObject(bodyStr)
        val cleaned = stripHtmlCleanly(root.optString("text", ""))
        if (cleaned.isBlank()) throw IllegalStateException("Empty tafsir")
        return cleaned
    }

    private fun fetchAlQuranCloudSingleAyah(editionId: String, surahId: Int, ayahNumber: Int): String {
        val url = "https://api.alquran.cloud/v1/ayah/$surahId:$ayahNumber/$editionId"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "QuranApp/1.0")
            .header("Accept", "application/json")
            .build()
        val bodyStr = client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            resp.body?.string() ?: throw IllegalStateException("Empty response")
        }
        val root = JSONObject(bodyStr)
        val data = root.optJSONObject("data")
            ?: throw IllegalStateException("No tafsir text found")
        val cleaned = stripHtmlCleanly(data.optString("text", ""))
        if (cleaned.isBlank()) throw IllegalStateException("Empty tafsir")
        return cleaned
    }

    private fun quranComTafsirId(packId: String): String? = when (packId) {
        "en.ibnkathir" -> "169"
        "en.maarif" -> "168"
        "ur.ibnkathir" -> "ur-tafsir-ibn-kathir"
        "ar.muyassar" -> "16"
        "ar.jalalayn" -> "ar-tafseer-al-jalalayn"
        "ar.saadi" -> "91"
        "ar.ibnkathir" -> "14"
        else -> null
    }

    private fun spa5kTafsirSlug(packId: String): String? = when (packId) {
        "en.ibnkathir" -> "en-tafisr-ibn-kathir"
        "en.maarif" -> "en-tafsir-maarif-ul-quran"
        "ur.ibnkathir" -> "ur-tafsir-ibn-kathir"
        "ar.muyassar" -> "ar-tafsir-muyassar"
        "ar.saadi" -> "ar-tafseer-al-saddi"
        "ar.ibnkathir" -> "ar-tafsir-ibn-kathir"
        else -> null
    }

    suspend fun deleteTranslationPack(pack: TranslationPack) = withContext(Dispatchers.IO) {
        cancelDownload(pack.id)
        val kind = if (pack.kind == "TAFSIR") DownloadKind.TAFSIR.name else DownloadKind.TRANSLATION.name
        downloadDao.deleteTranslationPack(pack.id)
        downloadDao.delete(kind, pack.id)
    }

    suspend fun isPackInstalled(pack: TranslationPack): Boolean = withContext(Dispatchers.IO) {
        if (pack.bundled) return@withContext true
        val kind = if (pack.kind == "TAFSIR") DownloadKind.TAFSIR.name else DownloadKind.TRANSLATION.name
        downloadDao.get(kind, pack.id)?.status == DownloadStatus.COMPLETED.name
    }

    suspend fun clearAllDownloadedPacks() = withContext(Dispatchers.IO) {
        activeJobs.keys.filter { !it.contains(":") }.forEach { cancelDownload(it) }
        hdPageManager.clearAll()
        downloadDao.clearAllDownloadedTranslationAyahs()
        downloadDao.deleteAllOfKind(DownloadKind.TRANSLATION.name)
        downloadDao.deleteAllOfKind(DownloadKind.TAFSIR.name)
        downloadDao.deleteAllOfKind(DownloadKind.HD_PAGES.name)
    }

    suspend fun getBundledPagesAndDbSizeBytes(): Long = withContext(Dispatchers.IO) {
        if (cachedBundledSizeBytes >= 0L) return@withContext cachedBundledSizeBytes
        var total = 0L
        val dbFile = context.getDatabasePath("quran.db")
        if (dbFile.exists()) {
            total += dbFile.length()
        } else {
            total += measureAssetBytes("quran.db")
        }
        for (page in 1..604) {
            val assetPath = "pages/page${page.toString().padStart(3, '0')}.png"
            total += measureAssetBytes(assetPath)
        }
        cachedBundledSizeBytes = total
        total
    }

    private fun measureAssetBytes(assetPath: String): Long {
        return runCatching {
            context.assets.openFd(assetPath).use { it.length }
        }.getOrElse {
            runCatching {
                context.assets.open(assetPath).use { input ->
                    val buf = ByteArray(16384)
                    var sum = 0L
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        sum += read
                    }
                    sum
                }
            }.getOrDefault(0L)
        }
    }

    fun calculateInstalledPagesSizeBytes(): Long {
        val cached = cachedBundledSizeBytes
        if (cached >= 0L) return cached
        val dbFile = context.getDatabasePath("quran.db")
        val dbBytes = if (dbFile.exists()) dbFile.length() else 0L
        return dbBytes
    }

    fun calculateDownloadedPacksBytes(downloads: List<DownloadEntity>): Long {
        return downloads
            .filter {
                (it.kind == DownloadKind.TRANSLATION.name || it.kind == DownloadKind.TAFSIR.name) &&
                    it.status == DownloadStatus.COMPLETED.name
            }
            .sumOf { it.sizeBytes }
    }

    private val inFlightScriptPages = ConcurrentHashMap.newKeySet<Int>()

    suspend fun prefetchScriptTextsForPages(pages: List<Int>): Boolean = withContext(Dispatchers.IO) {
        var insertedAny = false
        for (page in pages.distinct()) {
            if (page !in 1..604) continue
            val ayahs = quranRepo.getAyahsOnPage(page)
            if (ayahs.isEmpty()) continue
            val cachedIndopak = quranRepo.getScriptTextsForIndices(
                ayahs.map { it.globalIndex },
                com.example.data.prefs.ArabicScript.INDOPAK
            )
            if (cachedIndopak.size >= ayahs.size) continue
            if (!inFlightScriptPages.add(page)) continue
            try {
                if (checkNetworkPermission() == NetworkCheckResult.OFFLINE) continue
                val url = "https://api.quran.com/api/v4/verses/by_page/$page?per_page=50&fields=text_indopak_nastaleeq,text_imlaei"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "QuranApp/1.0")
                    .header("Accept", "application/json")
                    .build()
                val bodyStr = runCatching {
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) null else resp.body?.string()
                    }
                }.getOrNull() ?: continue
                val root = JSONObject(bodyStr)
                val verses = root.optJSONArray("verses") ?: continue
                val byKey = ayahs.associateBy { "${it.surahId}:${it.number}" }
                val rows = ArrayList<DownloadedTranslationAyahEntity>(verses.length() * 2)
                for (i in 0 until verses.length()) {
                    val v = verses.optJSONObject(i) ?: continue
                    val vk = v.optString("verse_key", "")
                    val entity = byKey[vk] ?: continue
                    val indopakText = v.optString("text_indopak_nastaleeq", "").trim()
                    val imlaeiText = v.optString("text_imlaei", "").trim()
                    if (indopakText.isNotEmpty()) {
                        rows.add(DownloadedTranslationAyahEntity("script.indopak", entity.globalIndex, indopakText))
                    }
                    if (imlaeiText.isNotEmpty()) {
                        rows.add(DownloadedTranslationAyahEntity("script.imlaei", entity.globalIndex, imlaeiText))
                    }
                }
                if (rows.isNotEmpty()) {
                    downloadDao.insertTranslationAyahs(rows)
                    insertedAny = true
                }
            } catch (_: Throwable) {
                // Offline fallback via ArabicDiacriticsHelper handles display seamlessly
            } finally {
                inFlightScriptPages.remove(page)
            }
        }
        insertedAny
    }

    fun calculateDownloadedAudioBytes(): Long {
        val root = File(context.filesDir, "audio")
        if (!root.exists()) return 0L
        return root.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    data class TranslationAudioSpeaker(
        val id: String,
        val language: String,
        val label: String,
        val translatorNote: String,
        val baseUrl: String
    ) {
        fun ayahUrl(surahId: Int, ayahNumber: Int): String {
            val s = surahId.toString().padStart(3, '0')
            val a = ayahNumber.toString().padStart(3, '0')
            return "$baseUrl/$s$a.mp3"
        }
    }

    companion object {
        /**
         * Verified, distinct verse-by-verse human translation audio editions hosted on EveryAyah.
         * Never alias multiple unrelated scholars to a single voice recording.
         */
        val VERIFIED_TRANSLATION_SPEAKERS: List<TranslationAudioSpeaker> = listOf(
            TranslationAudioSpeaker(
                id = "ur.jalandhry",
                language = "Urdu",
                label = "Fateh M. Jalandhari",
                translatorNote = "Voiced by Shamshad Ali Khan",
                baseUrl = "https://everyayah.com/data/translations/urdu_shamshad_ali_khan_46kbps"
            ),
            TranslationAudioSpeaker(
                id = "ur.farhat",
                language = "Urdu",
                label = "Dr. Farhat Hashmi",
                translatorNote = "Word-by-word Urdu audio",
                baseUrl = "https://everyayah.com/data/translations/urdu_farhat_hashmi"
            ),
            TranslationAudioSpeaker(
                id = "en.sahih",
                language = "English",
                label = "Ibrahim Walk",
                translatorNote = "Sahih International",
                baseUrl = "https://everyayah.com/data/English/Sahih_Intnl_Ibrahim_Walk_192kbps"
            )
        )

        fun verifiedSpeakersForPack(packId: String): List<TranslationAudioSpeaker> = when {
            packId.startsWith("ur.") -> VERIFIED_TRANSLATION_SPEAKERS.filter { it.language == "Urdu" }
            packId.startsWith("en.") -> VERIFIED_TRANSLATION_SPEAKERS.filter { it.language == "English" }
            else -> emptyList()
        }

        fun speakerById(speakerId: String): TranslationAudioSpeaker? =
            VERIFIED_TRANSLATION_SPEAKERS.firstOrNull { it.id == speakerId }

        fun translationAudioLangKey(packId: String): String? = when (packId) {
            "ur.jalandhry" -> "ur_jalandhry_khan"
            "ur.farhat" -> "ur_farhat_hashmi"
            "en.sahih" -> "en_sahih_walk"
            else -> null
        }

        fun translationAudioSpeakerLabel(packId: String): String? =
            speakerById(packId)?.let { "${it.label} (${it.translatorNote})" }

        fun translationAudioUrlForPack(packId: String, surahId: Int, ayahNumber: Int): String? =
            speakerById(packId)?.ayahUrl(surahId, ayahNumber)

        fun hasTranslationAudio(packId: String): Boolean = translationAudioLangKey(packId) != null

        internal fun buildQuranComTafsirPageUrl(baseUrl: String, surahId: Int, page: Int): String {
            val resourceId = baseUrl.substringBefore("?").trimEnd('/').substringAfterLast('/')
            return "https://api.quran.com/api/v4/tafsirs/$resourceId/by_chapter/$surahId?per_page=50&page=$page"
        }

        internal fun buildSpa5kTafsirSurahUrl(slug: String, surahId: Int): String {
            return "https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@latest/tafsir/$slug/$surahId.json"
        }

        internal fun parseSpa5kSurahTafsirJson(
            bodyStr: String,
            packId: String,
            surahId: Int,
            surahOffsets: Map<Int, Int>
        ): List<DownloadedTranslationAyahEntity> {
            val parsed = org.json.JSONTokener(bodyStr).nextValue()
            val arr = when (parsed) {
                is JSONObject -> parsed.optJSONArray("ayahs") ?: parsed.optJSONArray("verses")
                is org.json.JSONArray -> parsed
                else -> null
            } ?: return emptyList()
            val rows = ArrayList<DownloadedTranslationAyahEntity>(arr.length())
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val cleanText = stripHtmlCleanly(item.optString("text", ""))
                if (cleanText.isBlank()) continue
                val sId = item.optInt("surah", surahId).takeIf { it > 0 } ?: surahId
                val aNum = item.optInt("ayah", 0)
                if (aNum > 0) {
                    val offset = surahOffsets[sId]
                    if (offset != null) {
                        rows.add(
                            DownloadedTranslationAyahEntity(
                                translationId = packId,
                                ayahGlobalIndex = offset + aNum,
                                text = cleanText
                            )
                        )
                    }
                }
            }
            return rows
        }

        internal fun stripHtmlCleanly(html: String): String {
            return html
                .replace(Regex("(?i)<br\\s*/?>"), "\n")
                .replace(Regex("(?i)</p>"), "\n\n")
                .replace(Regex("(?i)</h[1-6]>"), "\n\n")
                .replace(Regex("<[^>]+>"), "")
                .replace("&nbsp;", " ")
                .replace("&quot;", "\"")
                .replace("&apos;", "'")
                .replace("&#39;", "'")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace(Regex("\\n{3,}"), "\n\n")
                .trim()
        }
    }
}
