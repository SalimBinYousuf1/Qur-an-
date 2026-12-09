package com.example.data.hadith

import androidx.compose.runtime.Immutable

@Immutable
data class HadithBook(
    val id: String,
    val titleEnglish: String,
    val titleArabic: String,
    val compilerEnglish: String,
    val totalCount: Int,
    val cdnSlug: String,
    val approxSizeLabel: String
)

@Immutable
data class HadithEntry(
    val bookId: String,
    val hadithNumber: Int,
    val chapterNumber: Int,
    val chapterTitle: String,
    val arabicText: String,
    val englishText: String,
    val narrator: String = "",
    val grade: String = "Sahih"
)
