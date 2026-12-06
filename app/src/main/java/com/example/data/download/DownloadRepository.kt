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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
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
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val activeJobs = ConcurrentHashMap<String, Job>()

    fun observeAllDownloads(): Flow<List<DownloadEntity>> = downloadDao.observeAll()
    fun observeAudioDownloads(): Flow<List<DownloadEntity>> = downloadDao.observeByKind(DownloadKind.AUDIO.name)

    fun audioPackId(reciterId: String, surahId: Int): String = "$reciterId:$surahId"

    fun audioSurahDir(reciterId: String, surahId: Int): File =
        File(context.filesDir, "audio/$reciterId/$surahId")

    fun audioAyahFile(reciterId: String, surahId: Int, ayahNumber: Int): File =
        File(audioSurahDir(reciterId, surahId), "$ayahNumber.mp3")

    suspend fun isSurahDownloaded(reciterId: String, surahId: Int): Boolean {
        val entity = downloadDao.get(DownloadKind.AUDIO.name, audioPackId(reciterId, surahId))
        return entity?.status == DownloadStatus.COMPLETED.name &&
            audioSurahDir(reciterId, surahId).exists()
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

    suspend fun downloadSurahAudio(reciter: Reciter, surahId: Int): Result<Unit> = withContext(Dispatchers.IO) {
        val packId = audioPackId(reciter.id, surahId)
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

                val percent = (ayahNum * 100) / surah.ayahCount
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
            downloadDao.upsert(
                DownloadEntity(
                    kind = DownloadKind.AUDIO.name,
                    packId = packId,
                    title = title,
                    path = dir.absolutePath,
                    sizeBytes = totalBytes,
                    sha256 = "",
                    status = DownloadStatus.PAUSED.name,
                    progressPercent = 0
                )
            )
            throw ce
        } catch (e: Exception) {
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
        try {
            val kind = if (pack.kind == "TAFSIR") DownloadKind.TAFSIR.name else DownloadKind.TRANSLATION.name
            downloadDao.upsert(
                DownloadEntity(
                    kind = kind,
                    packId = pack.id,
                    title = "${pack.name} (${pack.translator})",
                    path = "db:${pack.id}",
                    sizeBytes = 0L,
                    sha256 = "",
                    status = DownloadStatus.DOWNLOADING.name,
                    progressPercent = 10
                )
            )
            val request = Request.Builder().url(pack.url).header("User-Agent", "Mozilla/5.0").build()
            val bodyBytes = client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                resp.body?.bytes() ?: throw IllegalStateException("Empty response")
            }
            val tmpFile = File(context.cacheDir, "${pack.id}.txt")
            tmpFile.writeBytes(bodyBytes)
            val sha = Sha256Verifier.sha256(tmpFile)

            val surahs = quranRepo.getAllSurahs()
            val surahOffsets = HashMap<Int, Int>()
            var running = 0
            for (s in surahs) {
                surahOffsets[s.id] = running
                running += s.ayahCount
            }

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
            if (rows.size != 6236) {
                throw IllegalStateException("The download was incomplete. Try again.")
            }

            downloadDao.insertTranslationAyahs(rows)
            downloadDao.upsert(
                DownloadEntity(
                    kind = kind,
                    packId = pack.id,
                    title = "${pack.name} (${pack.translator})",
                    path = "db:${pack.id}",
                    sizeBytes = bodyBytes.size.toLong(),
                    sha256 = sha,
                    status = DownloadStatus.COMPLETED.name,
                    progressPercent = 100
                )
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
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

    fun calculateInstalledPagesSizeBytes(): Long {
        // Approximate size of bundled 604 pages in assets (~55 MB)
        return 55L * 1024L * 1024L
    }

    fun calculateDownloadedAudioBytes(): Long {
        val root = File(context.filesDir, "audio")
        if (!root.exists()) return 0L
        return root.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
}
