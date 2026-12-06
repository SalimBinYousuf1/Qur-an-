package com.example.data.quran

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "surah")
data class SurahEntity(
    @PrimaryKey val id: Int,
    val nameArabic: String,
    val nameEnglish: String,
    val nameTransliteration: String,
    val ayahCount: Int,
    val revelation: String,
    val startPage: Int,
    val startJuz: Int
)

@Entity(
    tableName = "ayah",
    indices = [
        Index(name = "idx_ayah_surah_number", value = ["surahId", "number"]),
        Index(name = "idx_ayah_page", value = ["page"])
    ]
)
data class AyahEntity(
    @PrimaryKey val globalIndex: Int,
    val surahId: Int,
    val number: Int,
    val page: Int,
    val juz: Int,
    val hizb: Int,
    val textUthmani: String,
    val textNormalized: String,
    val isSajdah: Boolean,
    val sajdahType: String?
)

@Entity(
    tableName = "ayah_box",
    indices = [
        Index(name = "idx_ayah_box_page", value = ["page"]),
        Index(name = "idx_ayah_box_ayah", value = ["ayahGlobalIndex"])
    ]
)
data class AyahBoxEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val ayahGlobalIndex: Int,
    val page: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
)

@Entity(tableName = "page")
data class PageEntity(
    @PrimaryKey val page: Int,
    val juz: Int,
    val firstAyahGlobalIndex: Int,
    val imageFile: String
)

@Entity(tableName = "juz")
data class JuzEntity(
    @PrimaryKey val id: Int,
    val startSurahId: Int,
    val startAyahNumber: Int,
    val startPage: Int,
    val firstAyahTextArabic: String
)

@Entity(
    tableName = "translation_ayah",
    primaryKeys = ["translationId", "ayahGlobalIndex"]
)
data class TranslationAyahEntity(
    val translationId: String,
    val ayahGlobalIndex: Int,
    val text: String
)

@Entity(
    tableName = "city",
    indices = [
        Index(name = "idx_city_name", value = ["name"])
    ]
)
data class CityEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val asciiName: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val timezone: String,
    val population: Int
)
