package com.example.data.download

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.prefs.AppPreferences
import com.example.data.quran.CatalogRepository
import com.example.data.quran.QuranRepository
import com.example.data.user.DownloadDao
import com.example.data.user.DownloadEntity
import com.example.data.user.DownloadKind
import com.example.data.user.DownloadStatus
import com.example.data.user.DownloadedTranslationAyahEntity
import com.example.domain.model.Reciter
import com.example.domain.model.TranslationPack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

enum class NetworkCheckResult {
    OK, OFFLINE, WIFI_REQUIRED
}

class DownloadRepository(
    private val context: Context,
    private val downloadDao: DownloadDao,
    private val quranRepo: QuranRepository,
    private val catalogRepo: CatalogRepository,
    private val prefs: AppPreferences
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private val activeJobs = ConcurrentHashMap<String, Job>()

    @Volatile
    private var cachedBundledSizeBytes: Long = -1L

    fun observeAllDownloads(): Flow<List<DownloadEntity>> = downloadDao.observeAll()
    fun observeAudioDownloads(): Flow<List<DownloadEntity>> = downloadDao.observeByKind(DownloadKind.AUDIO.name)

    fun audioPackId(reciterId: String, surahId: Int): String = "$reciterId:$surahId"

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
                    val manifestOk = java.io.File(dir, "manifest.sha256").exists()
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
                    val actualBytes = dir?.walkTopDown()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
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
                    downloadDao.upsert(
                        item.copy(
                            status = DownloadStatus.FAILED.name,
                            progressPercent = 0
                        )
                    )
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
        job.invokeOnCompletion { activeJobs.remove(packId) }
    }

    fun cancelDownload(packId: String) {
        activeJobs[packId]?.cancel()
        activeJobs.remove(packId)
    }

    suspend fun downloadSurahsBatch(reciter: Reciter, surahIds: List<Int>): Result<Int> = withContext(Dispatchers.IO) {
        var downloadedCount = 0
        for (surahId in surahIds) {
            currentCoroutineContext().ensureActive()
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
            val res = downloadSurahAudio(reciter, surahId)
            if (res.isFailure) {
                return@withContext Result.failure(
                    res.exceptionOrNull() ?: IllegalStateException("Download interrupted.")
                )
            }
            downloadedCount++
        }
        Result.success(downloadedCount)
    }

    suspend fun downloadSurahAudio(reciter: Reciter, surahId: Int): Result<Unit> = withContext(Dispatchers.IO) {
        val packId = audioPackId(reciter.id, surahId)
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
                val targetFile = audioAyahFile(reciter.id, surahId, ayahNum)
                val partFile = File(dir, "$ayahNum.mp3.part")
                val url = reciter.ayahAudioUrl(surahId, ayahNum)

                downloadWithResume(url, partFile, targetFile)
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
        } catch (ce: CancellationException) {
            val partialBytes = dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            val completedFiles = dir.listFiles { f -> f.isFile && f.extension == "mp3" }?.size ?: 0
            val partialPct = ((completedFiles * 100) / surah.ayahCount).coerceIn(0, 99)
            if (partialBytes > 0L) {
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
                downloadDao.delete(DownloadKind.AUDIO.name, packId)
            }
            throw ce
        } catch (e: Exception) {
            val partialBytes = dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            if (partialBytes > 0L) {
                val completedFiles = dir.listFiles { f -> f.isFile && f.extension == "mp3" }?.size ?: 0
                val partialPct = ((completedFiles * 100) / surah.ayahCount).coerceIn(0, 99)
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
            Result.failure(e)
        }
    }

    private fun downloadWithResume(url: String, partFile: File, targetFile: File) {
        if (targetFile.exists() && targetFile.length() > 0L) return

        val existingBytes = if (partFile.exists()) partFile.length() else 0L
        val reqBuilder = Request.Builder().url(url).header("User-Agent", "QuranApp/1.0")
        if (existingBytes > 0L) {
            reqBuilder.header("Range", "bytes=$existingBytes-")
        }

        client.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful && resp.code != 206) {
                throw IllegalStateException("HTTP ${resp.code}")
            }
            val body = resp.body ?: throw IllegalStateException("Empty body")
            val append = resp.code == 206 && existingBytes > 0L
            FileOutputStream(partFile, append).use { fos ->
                body.byteStream().use { input ->
                    val buf = ByteArray(8192)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        fos.write(buf, 0, read)
                    }
                }
            }
        }
        if (!partFile.renameTo(targetFile)) {
            partFile.copyTo(targetFile, overwrite = true)
            partFile.delete()
        }
    }

    suspend fun deleteAudioPack(packId: String) = withContext(Dispatchers.IO) {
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

        try {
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
                pack.url.contains("api.quran.com/api/v4/quran/tafsirs/") -> {
                    val baseUrl = pack.url.substringBefore("?").trimEnd('/')
                    val completedSurahs = java.util.concurrent.atomic.AtomicInteger(0)
                    val totalBytesAtomic = java.util.concurrent.atomic.AtomicLong(0L)
                    val totalRowsAtomic = java.util.concurrent.atomic.AtomicInteger(0)

                    // Download in concurrent waves of 6 chapters for speed while tracking live progress
                    for (wave in (1..114).chunked(6)) {
                        coroutineScope {
                            val waveResults = wave.map { surahId ->
                                async {
                                    fetchQuranComSurahTafsir(
                                        baseUrl = baseUrl,
                                        packId = pack.id,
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
                            if (waveRows.isNotEmpty()) {
                                downloadDao.insertTranslationAyahs(waveRows)
                                totalRowsAtomic.addAndGet(waveRows.size)
                            }
                            val done = completedSurahs.addAndGet(wave.size)
                            val pct = ((done * 97) / 114).coerceIn(2, 97)
                            downloadDao.upsert(
                                DownloadEntity(
                                    kind = kind,
                                    packId = pack.id,
                                    title = packTitle,
                                    path = "db:${pack.id}",
                                    sizeBytes = totalBytesAtomic.get(),
                                    sha256 = "",
                                    status = DownloadStatus.DOWNLOADING.name,
                                    progressPercent = pct
                                )
                            )
                        }
                    }

                    if (totalRowsAtomic.get() == 0) {
                        throw IllegalStateException("No tafsir entries returned by server.")
                    }
                    totalBytes = totalBytesAtomic.get()
                    finalSha = "qurancom:${pack.id}:${totalRowsAtomic.get()}"
                }

                pack.url.contains("api.alquran.cloud/v1/quran/") -> {
                    val req = Request.Builder().url(pack.url).header("User-Agent", "QuranApp/1.0").build()
                    val bodyBytes = client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                        resp.body?.bytes() ?: throw IllegalStateException("Empty response")
                    }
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

                else -> {
                    val request = Request.Builder().url(pack.url).header("User-Agent", "QuranApp/1.0").build()
                    val bodyBytes = client.newCall(request).execute().use { resp ->
                        if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                        resp.body?.bytes() ?: throw IllegalStateException("Empty response")
                    }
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
        } catch (ce: CancellationException) {
            downloadDao.delete(kind, pack.id)
            throw ce
        } catch (e: Exception) {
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
            Result.failure(e)
        }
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
            val pagedUrl = buildQuranComTafsirPageUrl(baseUrl, surahId, page)
            val req = Request.Builder().url(pagedUrl).header("User-Agent", "QuranApp/1.0").build()
            val bodyStr = client.newCall(req).execute().use { resp ->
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
                fetchAlQuranCloudSingleAyah(pack.id, surahId, ayahNumber)
            } else {
                val slugOrId = quranComTafsirId(pack.id)
                    ?: return@withContext Result.failure(IllegalStateException("Offline pack not installed."))
                runCatching {
                    fetchQuranComSingleAyah(slugOrId, surahId, ayahNumber)
                }.getOrElse { primaryErr ->
                    if (pack.id == "ar.muyassar" || pack.id == "ar.jalalayn") {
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
        val req = Request.Builder().url(url).header("User-Agent", "QuranApp/1.0").build()
        val bodyStr = client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            resp.body?.string() ?: throw IllegalStateException("Empty response")
        }
        val root = JSONObject(bodyStr)
        val tafsirObj = root.optJSONObject("tafsir")
            ?: throw IllegalStateException("No tafsir text found")
        val rawText = tafsirObj.optString("text", "")
        val cleaned = stripHtmlCleanly(rawText)
        if (cleaned.isBlank()) throw IllegalStateException("Empty tafsir")
        return cleaned
    }

    private fun fetchAlQuranCloudSingleAyah(editionId: String, surahId: Int, ayahNumber: Int): String {
        val url = "https://api.alquran.cloud/v1/ayah/$surahId:$ayahNumber/$editionId"
        val req = Request.Builder().url(url).header("User-Agent", "QuranApp/1.0").build()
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
        "ar.muyassar" -> "16"
        "ar.jalalayn" -> "ar-tafseer-al-jalalayn"
        "ar.saadi" -> "91"
        "ar.ibnkathir" -> "14"
        else -> null
    }

    suspend fun deleteTranslationPack(pack: TranslationPack) = withContext(Dispatchers.IO) {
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
        downloadDao.clearAllDownloadedTranslationAyahs()
        downloadDao.deleteAllOfKind(DownloadKind.TRANSLATION.name)
        downloadDao.deleteAllOfKind(DownloadKind.TAFSIR.name)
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

    fun calculateDownloadedAudioBytes(): Long {
        val root = File(context.filesDir, "audio")
        if (!root.exists()) return 0L
        return root.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    companion object {
        internal fun buildQuranComTafsirPageUrl(baseUrl: String, surahId: Int, page: Int): String {
            val resourceId = baseUrl.substringBefore("?").trimEnd('/').substringAfterLast('/')
            return "https://api.quran.com/api/v4/tafsirs/$resourceId?chapter_number=$surahId&per_page=50&page=$page"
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
