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

    suspend fun searchArabic(query: String, translationId: String, limit: Int, offset: Int): List<SearchHit> =
        withContext(Dispatchers.IO) {
            // Check reference first: e.g. "2:255" or "Al-Baqarah 255"
            val refHit = parseReference(query)?.let { (s, a) ->
                db.searchDao().findByReference(s, a, if (translationId == "none") "en.sahih" else translationId)
            }
            if (refHit != null && offset == 0) {
                return@withContext listOf(refHit)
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
            db.searchDao().searchRaw(
                SimpleSQLiteQuery(
                    sql,
                    arrayOf<Any>(if (translationId == "none") "en.sahih" else translationId, ftsMatch, limit, offset)
                )
            )
        }

    suspend fun searchTranslation(query: String, translationId: String, limit: Int, offset: Int): List<SearchHit> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return@withContext emptyList()
            val refHit = parseReference(trimmed)?.let { (s, a) ->
                db.searchDao().findByReference(s, a, if (translationId == "none") "en.sahih" else translationId)
            }
            if (refHit != null && offset == 0) {
                return@withContext listOf(refHit)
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
}
