package com.example.data.quran

import android.content.Context
import androidx.sqlite.db.SimpleSQLiteQuery
import com.example.data.user.UserDatabase
import com.example.domain.model.Reciter
import com.example.domain.model.TranslationPack
import com.example.domain.usecase.ArabicNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray

class CatalogRepository(private val context: Context) {
    private val recitersCache: List<Reciter> by lazy {
        val json = context.assets.open("reciters.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(json)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    Reciter(
                        id = obj.getString("id"),
                        nameEnglish = obj.getString("nameEnglish"),
                        nameArabic = obj.getString("nameArabic"),
                        style = obj.getString("style"),
                        styleArabic = obj.getString("styleArabic"),
                        baseUrl = obj.getString("baseUrl"),
                        bitrateKbps = obj.getInt("bitrateKbps"),
                        permissionRef = obj.getString("permissionRef")
                    )
                )
            }
        }
    }

    private val translationsCache: List<TranslationPack> by lazy {
        val json = context.assets.open("translations_catalog.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(json)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    TranslationPack(
                        id = obj.getString("id"),
                        language = obj.getString("language"),
                        name = obj.getString("name"),
                        translator = obj.getString("translator"),
                        license = obj.getString("license"),
                        url = obj.getString("url"),
                        bundled = obj.getBoolean("bundled"),
                        kind = obj.getString("kind"),
                        approxSizeKb = obj.getInt("approxSizeKb")
                    )
                )
            }
        }
    }

    fun getReciters(): List<Reciter> = recitersCache
    fun getReciter(id: String): Reciter = recitersCache.firstOrNull { it.id == id } ?: recitersCache.first()
    fun getTranslations(): List<TranslationPack> = translationsCache.filter { it.kind == "TRANSLATION" }
    fun getTafsirs(): List<TranslationPack> = translationsCache.filter { it.kind == "TAFSIR" }
    fun getTafsir(id: String): TranslationPack? =
        getTafsirs().firstOrNull { it.id == id } ?: getTafsirs().firstOrNull()
    fun getPack(id: String): TranslationPack? = translationsCache.firstOrNull { it.id == id }
    fun getAllPacks(): List<TranslationPack> = translationsCache
}

class QuranRepository(
    private val context: Context,
    private val db: QuranDatabase,
    private val userDb: UserDatabase
) {
    fun observeAllSurahs(): Flow<List<SurahEntity>> = db.surahDao().observeAllSurahs()
    fun observeAllJuzs(): Flow<List<JuzEntity>> = db.surahDao().observeAllJuzs()

    suspend fun verifyIntegrity(): Boolean = withContext(Dispatchers.IO) {
        val surahs = db.surahDao().countSurahs()
        val ayahs = db.ayahDao().countAyahs()
        val pages = db.pageDao().countPages()
        surahs == 114 && ayahs == 6236 && pages == 604
    }

    suspend fun getAllSurahs(): List<SurahEntity> = withContext(Dispatchers.IO) {
        db.surahDao().getAllSurahs()
    }

    suspend fun getSurah(id: Int): SurahEntity? = withContext(Dispatchers.IO) {
        db.surahDao().getSurah(id)
    }

    suspend fun getPage(page: Int): PageEntity? = withContext(Dispatchers.IO) {
        db.pageDao().getPage(page)
    }

    suspend fun pageAssetExists(page: Int): Boolean = withContext(Dispatchers.IO) {
        val fileName = "pages/page${page.toString().padStart(3, '0')}.png"
        runCatching { context.assets.open(fileName).use { true } }.getOrDefault(false)
    }

    suspend fun getAyahsOnPage(page: Int): List<AyahEntity> = withContext(Dispatchers.IO) {
        db.ayahDao().getAyahsOnPage(page)
    }

    suspend fun getBoxesForPage(page: Int): List<AyahBoxEntity> = withContext(Dispatchers.IO) {
        db.ayahDao().getBoxesForPage(page)
    }

    suspend fun getAyah(globalIndex: Int): AyahEntity? = withContext(Dispatchers.IO) {
        db.ayahDao().getAyah(globalIndex)
    }

    suspend fun getAyahBySurahAndNumber(surahId: Int, ayahNumber: Int): AyahEntity? = withContext(Dispatchers.IO) {
        db.ayahDao().getAyahBySurahAndNumber(surahId, ayahNumber)
    }

    suspend fun getAyahsInSurah(surahId: Int): List<AyahEntity> = withContext(Dispatchers.IO) {
        db.ayahDao().getAyahsInSurah(surahId)
    }

    suspend fun getTranslationText(translationId: String, globalIndex: Int): String? = withContext(Dispatchers.IO) {
        if (translationId == "none") return@withContext null
        if (translationId == "en.sahih") {
            db.ayahDao().getTranslationForAyah(translationId, globalIndex)
        } else {
            userDb.downloadDao().getDownloadedTranslationForAyah(translationId, globalIndex)
        }
    }

    suspend fun getAyahsWithTranslation(surahId: Int, translationId: String): List<AyahWithTranslation> =
        withContext(Dispatchers.IO) {
            if (translationId == "none") {
                db.ayahDao().getAyahsInSurah(surahId).map {
                    AyahWithTranslation(
                        it.globalIndex, it.surahId, it.number, it.page, it.juz, it.hizb,
                        it.textUthmani, it.textNormalized, it.isSajdah, it.sajdahType, null
                    )
                }
            } else if (translationId == "en.sahih") {
                db.ayahDao().getAyahsWithTranslation(surahId, translationId)
            } else {
                val ayahs = db.ayahDao().getAyahsInSurah(surahId)
                val map = userDb.downloadDao().getAllDownloadedTranslationForPack(translationId)
                    .associate { it.ayahGlobalIndex to it.text }
                ayahs.map {
                    AyahWithTranslation(
                        it.globalIndex, it.surahId, it.number, it.page, it.juz, it.hizb,
                        it.textUthmani, it.textNormalized, it.isSajdah, it.sajdahType, map[it.globalIndex]
                    )
                }
            }
        }

    suspend fun getTopCities(): List<CityEntity> = withContext(Dispatchers.IO) {
        db.cityDao().getTopCities()
    }

    suspend fun searchCities(query: String): List<CityEntity> = withContext(Dispatchers.IO) {
        if (query.isBlank()) db.cityDao().getTopCities()
        else db.cityDao().searchCities(query.trim())
    }

    suspend fun findNearestCity(lat: Double, lon: Double): CityEntity? = withContext(Dispatchers.IO) {
        findNearestCityFromList(lat, lon, db.cityDao().getAllCities())
    }

    suspend fun hasCompletedTafsirDownloads(): Boolean = withContext(Dispatchers.IO) {
        userDb.downloadDao().getAll().any {
            it.kind == com.example.data.user.DownloadKind.TAFSIR.name &&
                it.status == com.example.data.user.DownloadStatus.COMPLETED.name
        }
    }

    private suspend fun hydrateTranslationHits(hits: List<SearchHit>, translationId: String): List<SearchHit> {
        if (hits.isEmpty() || translationId == "none" || translationId == "en.sahih") return hits
        val downloadedMap = HashMap<Int, String>(hits.size)
        for (chunk in hits.map { it.globalIndex }.distinct().chunked(200)) {
            val pairs = userDb.downloadDao().getDownloadedForIndices(translationId, chunk)
            for (p in pairs) {
                downloadedMap[p.ayahGlobalIndex] = p.text
            }
        }
        return hits.map { hit ->
            val downloaded = downloadedMap[hit.globalIndex]
            if (!downloaded.isNullOrBlank()) hit.copy(translationText = downloaded) else hit
        }
    }

    suspend fun searchArabic(query: String, translationId: String, limit: Int, offset: Int): List<SearchHit> =
        withContext(Dispatchers.IO) {
            val effectiveTrans = if (translationId == "none") "en.sahih" else translationId
            // Check reference first: e.g. "2:255" or "Al-Baqarah 255"
            val refHit = parseReference(query)?.let { (s, a) ->
                db.searchDao().findByReference(s, a, "en.sahih")
            }
            if (refHit != null && offset == 0) {
                return@withContext hydrateTranslationHits(listOf(refHit), effectiveTrans)
            }

            val normalized = ArabicNormalizer.normalize(query)
            if (normalized.isBlank()) return@withContext emptyList()
            val tokens = normalized.split(" ").filter { it.isNotBlank() }
            val ftsMatch = tokens.joinToString(" ") { token ->
                val clean = token.replace("\"", "").replace("*", "")
                if (clean.isNotEmpty()) "${clean}*" else ""
            }.trim()
            if (ftsMatch.isEmpty()) return@withContext emptyList()

            val sql = """
                SELECT a.globalIndex, a.surahId, a.number, a.page, a.textUthmani, a.textNormalized,
                       s.nameEnglish AS surahNameEnglish, s.nameTransliteration AS surahNameTranslit,
                       s.nameArabic AS surahNameArabic, t.text AS translationText
                FROM search_fts f
                INNER JOIN ayah a ON a.globalIndex = f.ayahGlobalIndex
                INNER JOIN surah s ON s.id = a.surahId
                LEFT JOIN translation_ayah t ON t.ayahGlobalIndex = a.globalIndex AND t.translationId = ?
                WHERE search_fts MATCH ?
                ORDER BY a.globalIndex ASC
                LIMIT ? OFFSET ?
            """.trimIndent()
            val hits = db.searchDao().searchRaw(
                SimpleSQLiteQuery(
                    sql,
                    arrayOf<Any>("en.sahih", ftsMatch, limit, offset)
                )
            )
            hydrateTranslationHits(hits, effectiveTrans)
        }

    suspend fun searchTranslation(query: String, translationId: String, limit: Int, offset: Int): List<SearchHit> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return@withContext emptyList()
            val effectiveTrans = if (translationId == "none") "en.sahih" else translationId
            val refHit = parseReference(trimmed)?.let { (s, a) ->
                db.searchDao().findByReference(s, a, "en.sahih")
            }
            if (refHit != null && offset == 0) {
                return@withContext hydrateTranslationHits(listOf(refHit), effectiveTrans)
            }
            if (translationId == "en.sahih" || translationId == "none") {
                db.searchDao().searchTranslation("en.sahih", trimmed, limit, offset)
            } else {
                val matches = userDb.downloadDao().searchDownloadedTranslation(translationId, trimmed, limit, offset)
                val surahs = db.surahDao().getAllSurahs().associateBy { it.id }
                matches.mapNotNull { m ->
                    val ayah = db.ayahDao().getAyah(m.ayahGlobalIndex) ?: return@mapNotNull null
                    val s = surahs[ayah.surahId] ?: return@mapNotNull null
                    SearchHit(
                        globalIndex = ayah.globalIndex,
                        surahId = ayah.surahId,
                        number = ayah.number,
                        page = ayah.page,
                        textUthmani = ayah.textUthmani,
                        textNormalized = ayah.textNormalized,
                        surahNameEnglish = s.nameEnglish,
                        surahNameTranslit = s.nameTransliteration,
                        surahNameArabic = s.nameArabic,
                        translationText = m.text
                    )
                }
            }
        }

    suspend fun searchTafsir(query: String, preferredTafsirId: String?, limit: Int, offset: Int): List<SearchHit> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return@withContext emptyList()
            val downloadedTafsirs = userDb.downloadDao().getAll().filter {
                it.kind == com.example.data.user.DownloadKind.TAFSIR.name &&
                    it.status == com.example.data.user.DownloadStatus.COMPLETED.name
            }
            if (downloadedTafsirs.isEmpty()) return@withContext emptyList()
            val filterPackId = preferredTafsirId?.takeIf { id -> downloadedTafsirs.any { it.packId == id } }
            val matches = userDb.downloadDao().searchDownloadedTafsirs(filterPackId, trimmed, limit, offset)
            val surahs = db.surahDao().getAllSurahs().associateBy { it.id }
            matches.mapNotNull { m ->
                val ayah = db.ayahDao().getAyah(m.ayahGlobalIndex) ?: return@mapNotNull null
                val s = surahs[ayah.surahId] ?: return@mapNotNull null
                SearchHit(
                    globalIndex = ayah.globalIndex,
                    surahId = ayah.surahId,
                    number = ayah.number,
                    page = ayah.page,
                    textUthmani = ayah.textUthmani,
                    textNormalized = ayah.textNormalized,
                    surahNameEnglish = s.nameEnglish,
                    surahNameTranslit = s.nameTransliteration,
                    surahNameArabic = s.nameArabic,
                    translationText = extractSnippet(m.text, trimmed)
                )
            }
        }

    private suspend fun parseReference(raw: String): Pair<Int, Int>? {
        val trimmed = raw.trim()
        val colonMatch = Regex("^(\\d{1,3})\\s*[:：]\\s*(\\d{1,3})$").matchEntire(trimmed)
        if (colonMatch != null) {
            val s = colonMatch.groupValues[1].toIntOrNull() ?: return null
            val a = colonMatch.groupValues[2].toIntOrNull() ?: return null
            if (s in 1..114 && a >= 1) return s to a
        }
        val nameNumMatch = Regex("^([A-Za-z\\-'\\s]+?)\\s+(\\d{1,3})$").matchEntire(trimmed)
        if (nameNumMatch != null) {
            val name = nameNumMatch.groupValues[1].trim().lowercase()
            val a = nameNumMatch.groupValues[2].toIntOrNull() ?: return null
            val surah = db.surahDao().getAllSurahs().firstOrNull {
                it.nameTransliteration.lowercase().contains(name) ||
                    it.nameEnglish.lowercase().contains(name)
            }
            if (surah != null && a in 1..surah.ayahCount) {
                return surah.id to a
            }
        }
        return null
    }

    companion object {
        internal fun findNearestCityFromList(lat: Double, lon: Double, cities: List<CityEntity>): CityEntity? {
            if (cities.isEmpty()) return null
            var best: CityEntity? = null
            var bestDist = Double.MAX_VALUE
            for (city in cities) {
                val dist = sphericalDistanceKm(lat, lon, city.latitude, city.longitude)
                if (dist < bestDist) {
                    bestDist = dist
                    best = city
                }
            }
            return best
        }

        internal fun sphericalDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val r = 6371.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val sinLat = kotlin.math.sin(dLat / 2.0)
            val sinLon = kotlin.math.sin(dLon / 2.0)
            val a = sinLat * sinLat +
                kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
                sinLon * sinLon
            return 2.0 * r * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt((1.0 - a).coerceAtLeast(0.0)))
        }

        internal fun extractSnippet(text: String, query: String, maxLen: Int = 220): String {
            if (text.length <= maxLen) return text
            val idx = text.indexOf(query, ignoreCase = true)
            if (idx < 0) return text.take(maxLen).trimEnd() + "…"
            val half = maxLen / 2
            val start = (idx - half).coerceAtLeast(0)
            val end = (start + maxLen).coerceAtMost(text.length)
            val prefix = if (start > 0) "…" else ""
            val suffix = if (end < text.length) "…" else ""
            return prefix + text.substring(start, end).trim() + suffix
        }
    }
}
