package com.example.feature.recitation

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class WordByWordReciter(
    val quranComId: Int,
    val appReciterId: String,
    val name: String,
    val style: String,
    val arabicName: String
)

data class RecitationWord(
    val position: Int,
    val arabic: String,
    val translation: String,
    val transliteration: String,
    val startMs: Long,
    val endMs: Long
)

data class RecitationAyah(
    val verseNumber: Int,
    val verseKey: String,
    val startMs: Long,
    val endMs: Long,
    val words: List<RecitationWord>
) {
    val englishLine: String
        get() = words.joinToString(" ") { it.translation.trim() }
            .replace(Regex("\\s+"), " ")
            .trim()
}

data class RecitationSurahData(
    val surahId: Int,
    val recitationId: Int,
    val reciterName: String,
    val audioUrl: String,
    val totalDurationMs: Long,
    val ayahs: List<RecitationAyah>
)

data class ActiveWordPointer(
    val ayahIndex: Int,
    val wordIndex: Int
)

object WordByWordCatalog {
    /**
     * Reciters verified to return real millisecond word-level segments from
     * Quran.com API v4 chapter_recitations endpoint.
     */
    val reciters: List<WordByWordReciter> = listOf(
        WordByWordReciter(7, "alafasy", "Mishary Rashid Alafasy", "Murattal", "مشاري راشد العفاسي"),
        WordByWordReciter(6, "husary", "Mahmoud Khalil Al-Husary", "Murattal", "محمود خليل الحصري"),
        WordByWordReciter(12, "husary", "Mahmoud Khalil Al-Husary", "Muallim (Teacher)", "محمود خليل الحصري (معلم)"),
        WordByWordReciter(2, "abdul_basit", "AbdulBaset AbdulSamad", "Murattal", "عبد الباسط عبد الصمد"),
        WordByWordReciter(3, "sudais", "Abdur-Rahman As-Sudais", "Murattal", "عبد الرحمن السديس"),
        WordByWordReciter(9, "minshawi_murattal", "Mohamed Siddiq Al-Minshawi", "Murattal", "محمد صديق المنشاوي"),
        WordByWordReciter(4, "shatri", "Abu Bakr Ash-Shatri", "Murattal", "أبو بكر الشاطري"),
        WordByWordReciter(10, "shuraim", "Sa'ud Ash-Shuraym", "Murattal", "سعود الشريم")
    )

    fun reciterForAppId(appReciterId: String): WordByWordReciter {
        return reciters.firstOrNull { it.appReciterId == appReciterId } ?: reciters.first()
    }

    /**
     * Locates the currently spoken ayah & word index for [positionMs].
     * Pure function suitable for JVM unit testing.
     */
    fun findActiveWord(data: RecitationSurahData, positionMs: Long): ActiveWordPointer {
        if (data.ayahs.isEmpty()) return ActiveWordPointer(0, 0)
        val clamped = positionMs.coerceAtLeast(0L)

        var ayahIdx = data.ayahs.indexOfFirst { clamped in it.startMs..it.endMs }
        if (ayahIdx == -1) {
            ayahIdx = data.ayahs.indexOfLast { clamped >= it.startMs }.coerceAtLeast(0)
        }
        val ayah = data.ayahs[ayahIdx]
        if (ayah.words.isEmpty()) return ActiveWordPointer(ayahIdx, 0)

        var wordIdx = ayah.words.indexOfFirst { clamped >= it.startMs && clamped <= it.endMs }
        if (wordIdx == -1) {
            wordIdx = ayah.words.indexOfLast { clamped >= it.startMs }.coerceAtLeast(0)
        }
        return ActiveWordPointer(ayahIdx, wordIdx.coerceIn(0, ayah.words.lastIndex))
    }

    /**
     * Parses Quran.com chapter_recitations JSON + verses JSON into aligned [RecitationSurahData].
     * Pure parsing helper so tests can validate segment alignment directly.
     */
    fun parseAlignedData(
        surahId: Int,
        recitationId: Int,
        reciterName: String,
        timingsJson: String,
        versesJson: String
    ): RecitationSurahData {
        val timingRoot = JSONObject(timingsJson)
        val audioFile = timingRoot.getJSONObject("audio_file")
        val audioUrl = audioFile.getString("audio_url")
        val timestampsArr = audioFile.getJSONArray("timestamps")

        val timingByKey = HashMap<String, Triple<Long, Long, Map<Int, Pair<Long, Long>>>>()
        var maxEndMs = 0L

        for (i in 0 until timestampsArr.length()) {
            val tObj = timestampsArr.getJSONObject(i)
            val key = tObj.getString("verse_key")
            val fromMs = tObj.optLong("timestamp_from", 0L)
            val toMs = tObj.optLong("timestamp_to", fromMs)
            if (toMs > maxEndMs) maxEndMs = toMs

            val segArr = tObj.optJSONArray("segments") ?: JSONArray()
            val segMap = HashMap<Int, Pair<Long, Long>>()
            for (s in 0 until segArr.length()) {
                val seg = segArr.optJSONArray(s) ?: continue
                // Skip 1-element pause markers like [1]
                if (seg.length() >= 3) {
                    val pos = seg.optInt(0, -1)
                    val sStart = seg.optLong(1, fromMs)
                    val sEnd = seg.optLong(2, sStart)
                    if (pos > 0) {
                        val existing = segMap[pos]
                        if (existing == null) {
                            segMap[pos] = sStart to sEnd
                        } else {
                            // Keep widest span if reciter repeats a word segment
                            segMap[pos] = minOf(existing.first, sStart) to maxOf(existing.second, sEnd)
                        }
                    }
                }
            }
            timingByKey[key] = Triple(fromMs, toMs, segMap)
        }

        val versesRoot = JSONObject(versesJson)
        val versesArr = versesRoot.getJSONArray("verses")
        val ayahs = ArrayList<RecitationAyah>(versesArr.length())

        for (i in 0 until versesArr.length()) {
            val vObj = versesArr.getJSONObject(i)
            val verseNum = vObj.getInt("verse_number")
            val verseKey = vObj.getString("verse_key")
            val timingTriple = timingByKey[verseKey]
            val ayahStart = timingTriple?.first ?: 0L
            val ayahEnd = timingTriple?.second ?: ayahStart
            val segMap = timingTriple?.third ?: emptyMap()

            val wordsArr = vObj.optJSONArray("words") ?: JSONArray()
            val rawWords = ArrayList<Pair<Int, Triple<String, String, String>>>()
            for (w in 0 until wordsArr.length()) {
                val wObj = wordsArr.getJSONObject(w)
                if (wObj.optString("char_type_name") != "word") continue
                val pos = wObj.optInt("position", w + 1)
                val arabic = wObj.optString("text_uthmani").ifBlank { wObj.optString("text") }
                val translation = wObj.optJSONObject("translation")?.optString("text").orEmpty()
                val translit = wObj.optJSONObject("transliteration")?.optString("text").orEmpty()
                if (arabic.isNotBlank()) {
                    rawWords.add(pos to Triple(arabic, translation, translit))
                }
            }

            val wordCount = rawWords.size.coerceAtLeast(1)
            val ayahDuration = (ayahEnd - ayahStart).coerceAtLeast(wordCount * 200L)
            val builtWords = rawWords.mapIndexed { idx, (pos, textTriple) ->
                val exact = segMap[pos]
                val wStart = exact?.first ?: (ayahStart + (ayahDuration * idx) / wordCount)
                val wEnd = exact?.second ?: (ayahStart + (ayahDuration * (idx + 1)) / wordCount)
                RecitationWord(
                    position = pos,
                    arabic = textTriple.first,
                    translation = textTriple.second,
                    transliteration = textTriple.third,
                    startMs = wStart,
                    endMs = maxOf(wStart + 80L, wEnd)
                )
            }

            ayahs.add(
                RecitationAyah(
                    verseNumber = verseNum,
                    verseKey = verseKey,
                    startMs = ayahStart,
                    endMs = maxOf(ayahStart, ayahEnd),
                    words = builtWords
                )
            )
        }

        return RecitationSurahData(
            surahId = surahId,
            recitationId = recitationId,
            reciterName = reciterName,
            audioUrl = audioUrl,
            totalDurationMs = maxEndMs,
            ayahs = ayahs
        )
    }
}

class WordByWordRepository(context: Context) {
    private val cacheDir = File(context.cacheDir, "wbw_cache").apply { mkdirs() }
    private val memoryCache = HashMap<String, RecitationSurahData>()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    suspend fun loadSurah(
        surahId: Int,
        reciter: WordByWordReciter
    ): Result<RecitationSurahData> = withContext(Dispatchers.IO) {
        val memKey = "${reciter.quranComId}_$surahId"
        memoryCache[memKey]?.let { return@withContext Result.success(it) }

        runCatching {
            val timingFile = File(cacheDir, "timings_${reciter.quranComId}_$surahId.json")
            val versesFile = File(cacheDir, "verses_$surahId.json")

            val timingJson = if (timingFile.exists() && timingFile.length() > 64L) {
                timingFile.readText(Charsets.UTF_8)
            } else {
                val url = "https://api.quran.com/api/v4/chapter_recitations/${reciter.quranComId}/$surahId?segments=true"
                val text = fetchJson(url)
                timingFile.writeText(text, Charsets.UTF_8)
                text
            }

            val versesJson = if (versesFile.exists() && versesFile.length() > 64L) {
                versesFile.readText(Charsets.UTF_8)
            } else {
                val url = "https://api.quran.com/api/v4/verses/by_chapter/$surahId?language=en&words=true&word_fields=text_uthmani&per_page=300"
                val text = fetchJson(url)
                versesFile.writeText(text, Charsets.UTF_8)
                text
            }

            val parsed = WordByWordCatalog.parseAlignedData(
                surahId = surahId,
                recitationId = reciter.quranComId,
                reciterName = reciter.name,
                timingsJson = timingJson,
                versesJson = versesJson
            )
            memoryCache[memKey] = parsed
            parsed
        }
    }

    private fun fetchJson(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "QuranApp/1.0")
            .header("Accept", "application/json")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code} fetching $url")
            return resp.body?.string() ?: error("Empty response from $url")
        }
    }
}
