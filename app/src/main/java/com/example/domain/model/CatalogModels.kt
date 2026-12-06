package com.example.domain.model

import com.example.domain.usecase.ArabicNormalizer

data class Reciter(
    val id: String,
    val nameEnglish: String,
    val nameArabic: String,
    val style: String,
    val styleArabic: String,
    val baseUrl: String,
    val bitrateKbps: Int,
    val permissionRef: String
) {
    fun displayName(isArabic: Boolean): String = if (isArabic) nameArabic else nameEnglish
    fun displayStyle(isArabic: Boolean): String = if (isArabic) styleArabic else style
    fun ayahAudioUrl(surahId: Int, ayahNumber: Int): String =
        "${baseUrl}${surahId.toString().padStart(3, '0')}${ayahNumber.toString().padStart(3, '0')}.mp3"
}

data class TranslationPack(
    val id: String,
    val language: String,
    val name: String,
    val translator: String,
    val license: String,
    val url: String,
    val bundled: Boolean,
    val kind: String,
    val approxSizeKb: Int
)

fun formatNumber(value: Int, isArabic: Boolean): String =
    if (isArabic) ArabicNormalizer.toArabicIndic(value) else value.toString()
