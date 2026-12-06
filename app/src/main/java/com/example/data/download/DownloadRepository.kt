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

    suspend fun downloadSurahAudio(reciter: Reciter, surahId: Int): Result<Unit> = withContext(Dispatchers.IO) {
        val packId = audioPackId(reciter.id, surahId)
        val existing = downloadDao.get(DownloadKind.AUDIO.name, packId)
        if (existing?.status == DownloadStatus.COMPLETED.name && audioSurahDir(reciter.id, surahId).exists()) {
            return@withContext Result.success(Unit)
        }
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
                    progressPercent = 10
                )
            )

            val request = Request.Builder().url(pack.url).header("User-Agent", "QuranApp/1.0").build()
            val bodyBytes = client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                resp.body?.bytes() ?: throw IllegalStateException("Empty response")
            }

            downloadDao.upsert(
                DownloadEntity(
                    kind = kind,
                    packId = pack.id,
                    title = packTitle,
                    path = "db:${pack.id}",
                    sizeBytes = bodyBytes.size.toLong(),
                    sha256 = "",
                    status = DownloadStatus.DOWNLOADING.name,
                    progressPercent = 55
                )
            )

            val tmpFile = File(context.cacheDir, "${pack.id}.pack")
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
            if (pack.url.contains("api.quran.com/api/v4/quran/tafsirs/")) {
                val jsonText = bodyBytes.toString(Charsets.UTF_8)
                val root = JSONObject(jsonText)
                val arr = root.getJSONArray("tafsirs")
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    val verseKey = item.optString("verse_key", "")
                    val vkParts = verseKey.split(":")
                    if (vkParts.size == 2) {
                        val sId = vkParts[0].toIntOrNull()
                        val aNum = vkParts[1].toIntOrNull()
                        val rawHtml = item.optString("text", "")
                        if (sId != null && aNum != null && rawHtml.isNotBlank()) {
                            val offset = surahOffsets[sId]
                            if (offset != null) {
                                rows.add(
                                    DownloadedTranslationAyahEntity(
                                        translationId = pack.id,
                                        ayahGlobalIndex = offset + aNum,
                                        text = stripHtmlCleanly(rawHtml)
                                    )
                                )
                            }
                        }
                    }
                }
                if (rows.isEmpty()) {
                    throw IllegalStateException("The download was incomplete. Try again.")
                }
            } else {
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
                if (rows.size != 6236) {
                    throw IllegalStateException("The download was incomplete. Try again.")
                }
            }
            tmpFile.delete()

            downloadDao.upsert(
                DownloadEntity(
                    kind = kind,
                    packId = pack.id,
                    title = packTitle,
                    path = "db:${pack.id}",
                    sizeBytes = bodyBytes.size.toLong(),
                    sha256 = sha,
                    status = DownloadStatus.DOWNLOADING.name,
                    progressPercent = 85
                )
            )

            downloadDao.insertTranslationAyahs(rows)
            downloadDao.upsert(
                DownloadEntity(
                    kind = kind,
                    packId = pack.id,
                    title = packTitle,
                    path = "db:${pack.id}",
                    sizeBytes = bodyBytes.size.toLong(),
                    sha256 = sha,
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

    /**
     * Loads a single ayah's Tafsir from local Room cache if available;
     * otherwise fetches it on-demand from Quran.com v4 API and caches it in Room.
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
        val slugOrId = quranComTafsirId(pack.id)
            ?: return@withContext Result.failure(IllegalStateException("Offline pack not installed."))

        try {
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

    fun calculateInstalledPagesSizeBytes(): Long {
        return 55L * 1024L * 1024L
    }

    fun calculateDownloadedAudioBytes(): Long {
        val root = File(context.filesDir, "audio")
        if (!root.exists()) return 0L
        return root.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    companion object {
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
