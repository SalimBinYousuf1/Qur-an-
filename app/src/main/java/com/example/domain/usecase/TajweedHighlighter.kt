package com.example.domain.usecase

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString

/**
 * Lightweight, non-destructive Tajweed visual cues for Text reading mode.
 * Highlights core recitation marks without modifying any underlying Quranic characters:
 * - Ghunnah (Noon/Meem with Shaddah) in emerald/teal
 * - Qalqalah (ق ط ب ج د with Sukun) in sky blue
 * - Madd (maddah mark / superscript alef / آ) in warm crimson/amber
 */
object TajweedHighlighter {
    private const val SHADDAH = '\u0651'
    private const val SUKUN = '\u0652'
    private const val JAZM_SMALL_HEAD = '\u06E1'
    private const val MADDAH = '\u0653'
    private const val DAGGER_ALEF = '\u0670'
    private const val ALEF_MADDA = '\u0622'

    private val qalqalahLetters = charArrayOf('ق', 'ط', 'ب', 'ج', 'د')

    fun buildAnnotatedText(text: String, isDark: Boolean): AnnotatedString {
        if (text.isEmpty()) return AnnotatedString("")
        val ghunnahColor = if (isDark) Color(0xFF4FD1C5) else Color(0xFF0E7C66)
        val qalqalahColor = if (isDark) Color(0xFF63B3ED) else Color(0xFF1D62A6)
        val maddColor = if (isDark) Color(0xFFF6AD55) else Color(0xFFB45309)

        return buildAnnotatedString {
            append(text)
            var i = 0
            while (i < text.length) {
                val ch = text[i]
                var end = i + 1
                while (end < text.length && isCombiningMark(text[end])) {
                    end++
                }
                val slice = text.substring(i, end)

                val color = when {
                    ch == ALEF_MADDA || slice.indexOf(MADDAH) >= 0 || slice.indexOf(DAGGER_ALEF) >= 0 -> maddColor
                    (ch == 'ن' || ch == 'م') && slice.indexOf(SHADDAH) >= 0 -> ghunnahColor
                    ch in qalqalahLetters && (slice.indexOf(SUKUN) >= 0 || slice.indexOf(JAZM_SMALL_HEAD) >= 0) -> qalqalahColor
                    else -> null
                }

                if (color != null) {
                    addStyle(SpanStyle(color = color), start = i, end = end)
                }
                i = end
            }
        }
    }

    private fun isCombiningMark(c: Char): Boolean {
        val code = c.code
        return code in 0x064B..0x065F ||
            code == 0x0670 ||
            code in 0x06D6..0x06ED
    }
}
