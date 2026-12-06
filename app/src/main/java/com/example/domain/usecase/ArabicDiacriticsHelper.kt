package com.example.domain.usecase

/**
 * Preserves and polishes Arabic diacritics ("Silk" rendering & correction) with strict fidelity:
 * 1. Superscript alif (khanjari zabar / dagger alif, U+0670 ٰ) is a vowel mark in its own right above a letter.
 *    Keep it exactly as written and never treat it as a stray mark or damage it.
 * 2. Never add a fatha (zabar, U+064E) on any letter that already has a dagger alif (U+0670) above it.
 *    The dagger alif replaces the fatha.
 * 3. Add a fatha (U+064E) only where a word needs one and no dagger alif (U+0670) is present.
 * 4. Never change any other letter or mark, including shadda (U+0651), kasra (U+0650), damma (U+064F), and sukun (U+0652).
 */
object ArabicDiacriticsHelper {
    const val FATHA: Char = '\u064E'       // َ
    const val DAGGER_ALIF: Char = '\u0670' // ٰ (superscript alif / khanjari zabar)
    const val SHADDA: Char = '\u0651'      // ّ
    const val KASRA: Char = '\u0650'       // ِ
    const val DAMMA: Char = '\u064F'       // ُ
    const val SUKUN: Char = '\u0652'       // ْ
    const val FATHATAN: Char = '\u064B'    // ً
    const val DAMMATAN: Char = '\u064C'    // ٌ
    const val KASRATAN: Char = '\u064D'    // ٍ

    private data class ArabicCluster(
        val base: Char,
        val marks: MutableList<Char>
    )

    // Curated words where a letter needs a fatha when unmarked (never overriding existing marks or dagger alif)
    private val KNOWN_FATHA_POSITIONS: Map<String, Set<Int>> = mapOf(
        "اللّٰه" to setOf(0),
        "لِلّٰه" to emptySet(),
        "ذٰلِك" to setOf(2),
        "هٰذَا" to emptySet(),
        "الرَّحْمٰن" to setOf(2),
        "الرحمٰن" to setOf(2),
        "سُبْحٰن" to emptySet(),
        "إِلٰه" to emptySet(),
        "لٰكِن" to emptySet(),
        "صَلٰوة" to setOf(0),
        "زَكٰوة" to setOf(0),
        "السَّلَام" to setOf(2, 3),
        "عَلَيْكُم" to setOf(0, 1)
    )

    fun isArabicMark(ch: Char): Boolean {
        val code = ch.code
        return (code in 0x0610..0x061A) ||
            (code in 0x064B..0x065F) ||
            code == 0x0670 ||
            (code in 0x06D6..0x06ED)
    }

    private fun hasAnyShortVowelOrSukun(marks: List<Char>): Boolean {
        return marks.any {
            it == FATHA || it == KASRA || it == DAMMA || it == SUKUN ||
                it == FATHATAN || it == DAMMATAN || it == KASRATAN || it == DAGGER_ALIF
        }
    }

    private fun isArabicLetter(ch: Char): Boolean {
        val code = ch.code
        return code in 0x0621..0x064A || code == 0x0671
    }

    /**
     * Formats Arabic text for silky-clean diacritic display:
     * - Keeps U+0670 (dagger alif) intact on its letter.
     * - Ensures fatha (U+064E) is never present alongside U+0670 on the same letter cluster.
     * - Adds fatha only when explicitly needed on an unmarked letter without U+0670.
     * - Preserves all other letters and marks (shadda, kasra, damma, sukun, etc.).
     */
    fun correctSilkDiacritics(
        input: String,
        needsFatha: ((wordPlain: String, clusterIndex: Int, baseChar: Char, marks: List<Char>) -> Boolean)? = null
    ): String {
        if (input.isEmpty()) return input

        val result = StringBuilder(input.length + 8)
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            if (!isArabicLetter(ch)) {
                result.append(ch)
                i++
                continue
            }

            // Collect one contiguous Arabic word (letters + combining marks)
            val wordClusters = ArrayList<ArabicCluster>()
            while (i < input.length && (isArabicLetter(input[i]) || isArabicMark(input[i]))) {
                val base = input[i]
                i++
                val marks = ArrayList<Char>()
                while (i < input.length && isArabicMark(input[i])) {
                    marks.add(input[i])
                    i++
                }
                wordClusters.add(ArabicCluster(base, marks))
            }

            val wordKeyNoShortVowels = buildString {
                wordClusters.forEach { cluster ->
                    append(cluster.base)
                    cluster.marks.forEach { m ->
                        if (m == DAGGER_ALIF || m == SHADDA) append(m)
                    }
                }
            }
            val dictPositions = KNOWN_FATHA_POSITIONS[wordKeyNoShortVowels]

            wordClusters.forEachIndexed { idx, cluster ->
                val hasDaggerAlif = DAGGER_ALIF in cluster.marks
                if (hasDaggerAlif) {
                    // Rules 1 & 2: Keep U+0670 intact; dagger alif replaces fatha, so strip any redundant U+064E
                    cluster.marks.removeAll { it == FATHA }
                } else {
                    val alreadyVoweled = hasAnyShortVowelOrSukun(cluster.marks)
                    if (!alreadyVoweled) {
                        val shouldAddFatha = (dictPositions?.contains(idx) == true) ||
                            (needsFatha?.invoke(wordKeyNoShortVowels, idx, cluster.base, cluster.marks) == true)
                        if (shouldAddFatha) {
                            // Rule 3: Insert fatha after shadda (if any) without altering any existing mark
                            val insertIdx = if (SHADDA in cluster.marks) {
                                cluster.marks.indexOf(SHADDA) + 1
                            } else {
                                0
                            }
                            cluster.marks.add(insertIdx, FATHA)
                        }
                    }
                }

                // Rule 4: Emit base letter and all marks verbatim
                result.append(cluster.base)
                cluster.marks.forEach { result.append(it) }
            }
        }
        return result.toString()
    }

    /**
     * Display helper for Qur'anic Uthmani text and Arabic phrases:
     * preserves dagger alif (U+0670), avoids stacking redundant U+064E on U+0670 letters,
     * and leaves shadda/kasra/damma/sukun untouched.
     */
    fun formatSilkDisplay(text: String): String = correctSilkDiacritics(text)
}
