package com.example.data.hadith

import android.content.Context
import com.example.domain.usecase.QuranSearchEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class HadithBookDownloadStatus(
    val bookId: String,
    val isDownloaded: Boolean = false,
    val isDownloading: Boolean = false,
    val progressPercent: Int = 0,
    val cachedCount: Int = 0,
    val sizeBytes: Long = 0L,
    val errorMessage: String? = null
)

class HadithRepository(private val context: Context) {

    companion object {
        private const val CDN_BASE = "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions"

        fun editionUrls(langPrefix: String, slug: String): List<String> {
            val normalizedSlug = slug.trim().lowercase()
            val slugs = if (normalizedSlug == "nawawi") listOf("nawawi", "nawawi40") else listOf(normalizedSlug)
            return slugs.flatMap { s ->
                listOf(
                    "$CDN_BASE/$langPrefix-$s.min.json",
                    "$CDN_BASE/$langPrefix-$s.json"
                )
            }
        }

        fun arabicEditionUrl(slug: String): String = editionUrls("ara", slug).first()
        fun englishEditionUrl(slug: String): String = editionUrls("eng", slug).first()
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inMemoryCache = ConcurrentHashMap<String, List<HadithEntry>>()
    private val activeJobs = ConcurrentHashMap<String, Job>()

    private val hadithDir: File
        get() = File(context.filesDir, "hadith").apply { mkdirs() }

    private fun bookFile(bookId: String): File = File(hadithDir, "$bookId.json")

    private val _bookStatuses = MutableStateFlow(buildInitialStatusMap())
    val bookStatuses: StateFlow<Map<String, HadithBookDownloadStatus>> = _bookStatuses.asStateFlow()

    private fun buildInitialStatusMap(): Map<String, HadithBookDownloadStatus> {
        return BundledHadithSeed.books.associate { book ->
            val file = bookFile(book.id)
            val downloaded = file.exists() && file.length() > 1024L
            book.id to HadithBookDownloadStatus(
                bookId = book.id,
                isDownloaded = downloaded,
                isDownloading = false,
                progressPercent = if (downloaded) 100 else 0,
                cachedCount = if (downloaded) book.totalCount else BundledHadithSeed.starterHadiths.count { it.bookId == book.id },
                sizeBytes = if (downloaded) file.length() else 0L
            )
        }
    }

    fun getBooks(): List<HadithBook> = BundledHadithSeed.books

    fun getBook(bookId: String): HadithBook? =
        BundledHadithSeed.books.firstOrNull { it.id == bookId }

    suspend fun getHadithsForBook(bookId: String): List<HadithEntry> = withContext(Dispatchers.IO) {
        inMemoryCache[bookId]?.let { return@withContext it }
        val file = bookFile(bookId)
        if (file.exists() && file.length() > 200L) {
            val parsed = runCatching { parseLocalFile(bookId, file) }.getOrNull()
            if (!parsed.isNullOrEmpty()) {
                inMemoryCache[bookId] = parsed
                _bookStatuses.update { cur ->
                    val prev = cur[bookId] ?: HadithBookDownloadStatus(bookId)
                    cur + (bookId to prev.copy(
                        isDownloaded = true,
                        cachedCount = parsed.size,
                        sizeBytes = file.length()
                    ))
                }
                return@withContext parsed
            }
        }
        BundledHadithSeed.starterHadiths.filter { it.bookId == bookId }
    }

    suspend fun searchHadiths(query: String, bookId: String? = null): List<HadithEntry> = withContext(Dispatchers.IO) {
        val trimmed = QuranSearchEngine.toLatinDigits(query).trim()
        val intent = QuranSearchEngine.parseHadithReference(trimmed)
        val numQuery = intent?.hadithNumber ?: trimmed.toIntOrNull()
        val effectiveBookId = bookId ?: intent?.bookId
        val effectiveText = when {
            intent != null && intent.hadithNumber == null -> intent.textQuery.trim()
            else -> trimmed
        }
        val targetBooks = if (effectiveBookId != null) {
            listOf(effectiveBookId)
        } else {
            BundledHadithSeed.books.map { it.id }
        }

        val exactMatches = ArrayList<HadithEntry>()
        val partialMatches = ArrayList<HadithEntry>()
        for (id in targetBooks) {
            val entries = getHadithsForBook(id)
            if (trimmed.isBlank() || (intent != null && numQuery == null && effectiveText.isBlank())) {
                exactMatches.addAll(entries.take(50))
            } else {
                for (h in entries) {
                    if (numQuery != null) {
                        when {
                            h.hadithNumber == numQuery -> exactMatches.add(h)
                            h.hadithNumber.toString().contains(numQuery.toString()) -> partialMatches.add(h)
                        }
                    } else if (effectiveText.isNotEmpty()) {
                        val textMatched = h.englishText.contains(effectiveText, ignoreCase = true) ||
                            h.arabicText.contains(effectiveText, ignoreCase = true) ||
                            h.chapterTitle.contains(effectiveText, ignoreCase = true) ||
                            h.narrator.contains(effectiveText, ignoreCase = true)
                        if (textMatched) partialMatches.add(h)
                    }
                    if (exactMatches.size + partialMatches.size >= 160) break
                }
            }
            if (exactMatches.size + partialMatches.size >= 160) break
        }
        (exactMatches + partialMatches).take(150)
    }

    suspend fun getHadithFor12HourIndex(index: Int): HadithEntry = withContext(Dispatchers.IO) {
        val pool = BundledHadithSeed.starterHadiths
        val safeIdx = ((index % pool.size) + pool.size) % pool.size
        pool[safeIdx]
    }

    fun startBookDownload(
        book: HadithBook,
        onError: (String) -> Unit = {}
    ) {
        if (activeJobs[book.id]?.isActive == true) return
        val job = scope.launch {
            updateStatus(book.id) {
                it.copy(isDownloading = true, progressPercent = 5, errorMessage = null)
            }
            val result = runCatching { downloadAndCacheBook(book) }
            result.onSuccess { count ->
                val file = bookFile(book.id)
                updateStatus(book.id) {
                    it.copy(
                        isDownloaded = true,
                        isDownloading = false,
                        progressPercent = 100,
                        cachedCount = count,
                        sizeBytes = file.length(),
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                val msg = err.message?.takeIf { it.isNotBlank() } ?: "Could not download ${book.titleEnglish}."
                updateStatus(book.id) {
                    it.copy(
                        isDownloading = false,
                        progressPercent = 0,
                        errorMessage = msg
                    )
                }
                withContext(Dispatchers.Main) { onError(msg) }
            }
            activeJobs.remove(book.id)
        }
        activeJobs[book.id] = job
    }

    fun cancelBookDownload(bookId: String) {
        activeJobs.remove(bookId)?.cancel()
        updateStatus(bookId) {
            it.copy(isDownloading = false, progressPercent = 0)
        }
    }

    suspend fun deleteBookDownload(bookId: String) = withContext(Dispatchers.IO) {
        cancelBookDownload(bookId)
        inMemoryCache.remove(bookId)
        runCatching { bookFile(bookId).delete() }
        val starterCount = BundledHadithSeed.starterHadiths.count { it.bookId == bookId }
        updateStatus(bookId) {
            it.copy(
                isDownloaded = false,
                isDownloading = false,
                progressPercent = 0,
                cachedCount = starterCount,
                sizeBytes = 0L,
                errorMessage = null
            )
        }
    }

    private suspend fun downloadAndCacheBook(book: HadithBook): Int {
        currentCoroutineContext().ensureActive()
        val engJson = fetchFirstSuccessfulJson(editionUrls("eng", book.cdnSlug))
            ?: throw IllegalStateException("Unable to reach Hadith library servers.")
        updateStatus(book.id) { it.copy(progressPercent = 42) }
        currentCoroutineContext().ensureActive()

        val araJson = fetchFirstSuccessfulJson(editionUrls("ara", book.cdnSlug))
        updateStatus(book.id) { it.copy(progressPercent = 76) }
        currentCoroutineContext().ensureActive()

        val engObj = JSONObject(engJson)
        val engMetadata = engObj.optJSONObject("metadata")
        val sectionsObj = engMetadata?.optJSONObject("sections")
        val sectionDetailsObj = engMetadata?.optJSONObject("section_details")
        val engArr = engObj.optJSONArray("hadiths") ?: JSONArray()

        val araMap = HashMap<Int, String>(engArr.length())
        if (!araJson.isNullOrBlank()) {
            val araObj = JSONObject(araJson)
            val araArr = araObj.optJSONArray("hadiths") ?: JSONArray()
            for (i in 0 until araArr.length()) {
                val h = araArr.optJSONObject(i) ?: continue
                val num = h.optInt("hadithnumber", -1)
                val text = h.optString("text", "").trim()
                if (num > 0 && text.isNotEmpty()) {
                    araMap[num] = text
                }
            }
        }

        // Build fast hadith -> section lookup
        val sectionRanges = mutableListOf<Triple<Int, Int, Int>>()
        if (sectionDetailsObj != null) {
            val keys = sectionDetailsObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val secNum = key.toIntOrNull() ?: continue
                val det = sectionDetailsObj.optJSONObject(key) ?: continue
                val first = det.optInt("hadithnumber_first", 0)
                val last = det.optInt("hadithnumber_last", 0)
                if (first > 0 && last >= first) {
                    sectionRanges.add(Triple(first, last, secNum))
                }
            }
        }

        fun findSectionNum(hNum: Int, fallbackSec: Int): Int {
            for ((f, l, sec) in sectionRanges) {
                if (hNum in f..l) return sec
            }
            return fallbackSec
        }

        val entries = ArrayList<HadithEntry>(engArr.length())
        val outJsonArray = JSONArray()

        for (i in 0 until engArr.length()) {
            if (i % 500 == 0) currentCoroutineContext().ensureActive()
            val obj = engArr.optJSONObject(i) ?: continue
            val num = obj.optInt("hadithnumber", i + 1)
            val engText = obj.optString("text", "").trim()
            val araText = araMap[num].orEmpty()
            if (engText.isEmpty() && araText.isEmpty()) continue

            val refSec = obj.optJSONObject("reference")?.optInt("book", 0) ?: 0
            val secNum = findSectionNum(num, refSec)
            val secTitle = sectionsObj?.optString(secNum.toString(), "")?.takeIf { it.isNotBlank() }
                ?: "Chapter $secNum"
            val gradesArr = obj.optJSONArray("grades")
            val grade = gradesArr?.optJSONObject(0)?.optString("grade", "")?.takeIf { it.isNotBlank() }
                ?: if (book.id == "bukhari" || book.id == "muslim") "Sahih" else ""

            entries.add(
                HadithEntry(
                    bookId = book.id,
                    hadithNumber = num,
                    chapterNumber = secNum,
                    chapterTitle = secTitle,
                    arabicText = araText,
                    englishText = engText,
                    narrator = "",
                    grade = grade
                )
            )
            outJsonArray.put(
                JSONObject()
                    .put("n", num)
                    .put("c", secNum)
                    .put("ct", secTitle)
                    .put("a", araText)
                    .put("e", engText)
                    .put("g", grade)
            )
        }

        if (entries.isEmpty()) {
            throw IllegalStateException("Hadith collection returned empty data.")
        }

        val tmp = File(hadithDir, "${book.id}.json.part")
        tmp.writeText(outJsonArray.toString(), Charsets.UTF_8)
        val dest = bookFile(book.id)
        if (dest.exists()) dest.delete()
        if (!tmp.renameTo(dest)) {
            tmp.copyTo(dest, overwrite = true)
            tmp.delete()
        }
        inMemoryCache[book.id] = entries
        return entries.size
    }

    private fun fetchFirstSuccessfulJson(urls: List<String>): String? {
        for (url in urls) {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "QuranApp/1.0")
                .header("Accept", "application/json")
                .build()
            val res = runCatching {
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string() else null
                }
            }.getOrNull()
            if (!res.isNullOrBlank()) return res
        }
        return null
    }

    private fun parseLocalFile(bookId: String, file: File): List<HadithEntry> {
        val raw = file.readText(Charsets.UTF_8)
        val arr = JSONArray(raw)
        val list = ArrayList<HadithEntry>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(
                HadithEntry(
                    bookId = bookId,
                    hadithNumber = o.optInt("n", i + 1),
                    chapterNumber = o.optInt("c", 1),
                    chapterTitle = o.optString("ct", ""),
                    arabicText = o.optString("a", ""),
                    englishText = o.optString("e", ""),
                    narrator = o.optString("r", ""),
                    grade = o.optString("g", "")
                )
            )
        }
        return list
    }

    private fun updateStatus(
        bookId: String,
        transform: (HadithBookDownloadStatus) -> HadithBookDownloadStatus
    ) {
        _bookStatuses.update { cur ->
            val prev = cur[bookId] ?: HadithBookDownloadStatus(bookId)
            cur + (bookId to transform(prev))
        }
    }
}
