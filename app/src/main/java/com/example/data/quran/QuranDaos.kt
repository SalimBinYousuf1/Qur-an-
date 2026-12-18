package com.example.data.quran

import androidx.room.Dao
import androidx.room.Query
import androidx.room.RawQuery
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.coroutines.flow.Flow

data class AyahWithTranslation(
    val globalIndex: Int,
    val surahId: Int,
    val number: Int,
    val page: Int,
    val juz: Int,
    val hizb: Int,
    val textUthmani: String,
    val textNormalized: String,
    val isSajdah: Boolean,
    val sajdahType: String?,
    val translationText: String?
)

data class BuiltInTranslationPair(
    val ayahGlobalIndex: Int,
    val text: String
)

data class SearchHit(
    val globalIndex: Int,
    val surahId: Int,
    val number: Int,
    val page: Int,
    val textUthmani: String,
    val textNormalized: String,
    val surahNameEnglish: String,
    val surahNameTranslit: String,
    val surahNameArabic: String,
    val translationText: String?
)

@Dao
interface SurahDao {
    @Query("SELECT * FROM surah ORDER BY id ASC")
    fun observeAllSurahs(): Flow<List<SurahEntity>>

    @Query("SELECT * FROM surah ORDER BY id ASC")
    suspend fun getAllSurahs(): List<SurahEntity>

    @Query("SELECT * FROM surah WHERE id = :id")
    suspend fun getSurah(id: Int): SurahEntity?

    @Query("SELECT * FROM juz ORDER BY id ASC")
    fun observeAllJuzs(): Flow<List<JuzEntity>>

    @Query("SELECT COUNT(*) FROM surah")
    suspend fun countSurahs(): Int
}

@Dao
interface AyahDao {
    @Query("SELECT * FROM ayah WHERE globalIndex = :globalIndex")
    suspend fun getAyah(globalIndex: Int): AyahEntity?

    @Query("SELECT * FROM ayah WHERE surahId = :surahId AND number = :ayahNumber LIMIT 1")
    suspend fun getAyahBySurahAndNumber(surahId: Int, ayahNumber: Int): AyahEntity?

    @Query("SELECT * FROM ayah WHERE page = :page ORDER BY globalIndex ASC")
    suspend fun getAyahsOnPage(page: Int): List<AyahEntity>

    @Query("SELECT * FROM ayah WHERE surahId = :surahId ORDER BY number ASC")
    suspend fun getAyahsInSurah(surahId: Int): List<AyahEntity>

    @Query(
        """
        SELECT a.globalIndex, a.surahId, a.number, a.page, a.juz, a.hizb,
               a.textUthmani, a.textNormalized, a.isSajdah, a.sajdahType,
               t.text AS translationText
        FROM ayah a
        LEFT JOIN translation_ayah t
          ON t.ayahGlobalIndex = a.globalIndex AND t.translationId = :translationId
        WHERE a.surahId = :surahId
        ORDER BY a.number ASC
        """
    )
    suspend fun getAyahsWithTranslation(surahId: Int, translationId: String): List<AyahWithTranslation>

    @Query("SELECT text FROM translation_ayah WHERE translationId = :translationId AND ayahGlobalIndex = :globalIndex LIMIT 1")
    suspend fun getTranslationForAyah(translationId: String, globalIndex: Int): String?

    @Query("SELECT ayahGlobalIndex, text FROM translation_ayah WHERE translationId = :translationId AND ayahGlobalIndex IN (:globalIndices)")
    suspend fun getTranslationsForIndices(translationId: String, globalIndices: List<Int>): List<BuiltInTranslationPair>

    @Query("SELECT * FROM ayah_box WHERE page = :page ORDER BY id ASC")
    suspend fun getBoxesForPage(page: Int): List<AyahBoxEntity>

    @Query("SELECT COUNT(*) FROM ayah")
    suspend fun countAyahs(): Int
}

@Dao
interface PageDao {
    @Query("SELECT * FROM page WHERE page = :page")
    suspend fun getPage(page: Int): PageEntity?

    @Query("SELECT COUNT(*) FROM page")
    suspend fun countPages(): Int
}

@Dao
interface CityDao {
    @Query("SELECT * FROM city")
    suspend fun getAllCities(): List<CityEntity>

    @Query("SELECT * FROM city ORDER BY population DESC LIMIT 40")
    suspend fun getTopCities(): List<CityEntity>

    @Query("SELECT * FROM city WHERE name LIKE '%' || :query || '%' OR asciiName LIKE '%' || :query || '%' ORDER BY population DESC LIMIT 50")
    suspend fun searchCities(query: String): List<CityEntity>

    @Query("SELECT * FROM city WHERE id = :id LIMIT 1")
    suspend fun getCity(id: Int): CityEntity?
}

@Dao
interface SearchDao {
    @RawQuery
    suspend fun searchRaw(query: SupportSQLiteQuery): List<SearchHit>

    @Query(
        """
        SELECT a.globalIndex, a.surahId, a.number, a.page, a.textUthmani, a.textNormalized,
               s.nameEnglish AS surahNameEnglish, s.nameTransliteration AS surahNameTranslit,
               s.nameArabic AS surahNameArabic, t.text AS translationText
        FROM ayah a
        INNER JOIN surah s ON s.id = a.surahId
        INNER JOIN translation_ayah t ON t.ayahGlobalIndex = a.globalIndex AND t.translationId = :translationId
        WHERE t.text LIKE '%' || :query || '%'
        ORDER BY a.globalIndex ASC
        LIMIT :limit OFFSET :offset
        """
    )
    suspend fun searchTranslation(translationId: String, query: String, limit: Int, offset: Int): List<SearchHit>

    @Query(
        """
        SELECT a.globalIndex, a.surahId, a.number, a.page, a.textUthmani, a.textNormalized,
               s.nameEnglish AS surahNameEnglish, s.nameTransliteration AS surahNameTranslit,
               s.nameArabic AS surahNameArabic, t.text AS translationText
        FROM ayah a
        INNER JOIN surah s ON s.id = a.surahId
        LEFT JOIN translation_ayah t ON t.ayahGlobalIndex = a.globalIndex AND t.translationId = :translationId
        WHERE a.surahId = :surahId AND a.number = :ayahNumber
        LIMIT 1
        """
    )
    suspend fun findByReference(surahId: Int, ayahNumber: Int, translationId: String): SearchHit?

    @Query(
        """
        SELECT a.globalIndex, a.surahId, a.number, a.page, a.textUthmani, a.textNormalized,
               s.nameEnglish AS surahNameEnglish, s.nameTransliteration AS surahNameTranslit,
               s.nameArabic AS surahNameArabic, t.text AS translationText
        FROM ayah a
        INNER JOIN surah s ON s.id = a.surahId
        LEFT JOIN translation_ayah t ON t.ayahGlobalIndex = a.globalIndex AND t.translationId = :translationId
        WHERE a.page = :page
        ORDER BY a.globalIndex ASC
        LIMIT 1
        """
    )
    suspend fun findFirstOnPage(page: Int, translationId: String): SearchHit?

    @Query(
        """
        SELECT a.globalIndex, a.surahId, a.number, a.page, a.textUthmani, a.textNormalized,
               s.nameEnglish AS surahNameEnglish, s.nameTransliteration AS surahNameTranslit,
               s.nameArabic AS surahNameArabic, t.text AS translationText
        FROM juz j
        INNER JOIN ayah a ON a.surahId = j.startSurahId AND a.number = j.startAyahNumber
        INNER JOIN surah s ON s.id = a.surahId
        LEFT JOIN translation_ayah t ON t.ayahGlobalIndex = a.globalIndex AND t.translationId = :translationId
        WHERE j.id = :juzId
        LIMIT 1
        """
    )
    suspend fun findJuzStart(juzId: Int, translationId: String): SearchHit?

    @Query(
        """
        SELECT a.globalIndex, a.surahId, a.number, a.page, a.textUthmani, a.textNormalized,
               s.nameEnglish AS surahNameEnglish, s.nameTransliteration AS surahNameTranslit,
               s.nameArabic AS surahNameArabic, t.text AS translationText
        FROM ayah a
        INNER JOIN surah s ON s.id = a.surahId
        LEFT JOIN translation_ayah t ON t.ayahGlobalIndex = a.globalIndex AND t.translationId = :translationId
        WHERE a.isSajdah = 1
        ORDER BY a.globalIndex ASC
        """
    )
    suspend fun findAllSajdahHits(translationId: String): List<SearchHit>
}
