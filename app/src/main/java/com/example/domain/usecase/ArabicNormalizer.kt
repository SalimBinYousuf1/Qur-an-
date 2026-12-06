package com.example.domain.usecase

object ArabicNormalizer {
    private val HARAKAT_AND_MARKS = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]")
    private val ALEF_VARIANTS = Regex("[أإآٱ]")
    private val TATWEEL = Regex("\\u0640")
    private val MULTI_SPACE = Regex("\\s+")

    fun normalize(input: String): String {
        return input
            .replace(HARAKAT_AND_MARKS, "")
            .replace(ALEF_VARIANTS, "ا")
            .replace('ى', 'ي')
            .replace('ة', 'ه')
            .replace(TATWEEL, "")
            .replace(MULTI_SPACE, " ")
            .trim()
    }

    private val ARABIC_INDIC_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    fun toArabicIndic(number: Int): String = toArabicIndic(number.toString())

    fun toArabicIndic(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            if (ch in '0'..'9') {
                sb.append(ARABIC_INDIC_DIGITS[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }
}
