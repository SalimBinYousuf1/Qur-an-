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

    // Complete 114 Surah names stored bare in quran.db -> canonical mushaf form with full zabar/zeer/paesh/harakat
    private val SURAH_NAMES_WITH_HARAKAT: Map<String, String> = mapOf(
        "الفاتحة" to "ٱلْفَاتِحَةُ",
        "البقرة" to "ٱلْبَقَرَةُ",
        "آل عمران" to "آلِ عِمْرَانَ",
        "النساء" to "ٱلنِّسَاءُ",
        "المائدة" to "ٱلْمَائِدَةُ",
        "الأنعام" to "ٱلْأَنْعَامُ",
        "الأعراف" to "ٱلْأَعْرَافُ",
        "الأنفال" to "ٱلْأَنْفَالُ",
        "التوبة" to "ٱلتَّوْبَةُ",
        "يونس" to "يُونُسُ",
        "هود" to "هُودٌ",
        "يوسف" to "يُوسُفُ",
        "الرعد" to "ٱلرَّعْدُ",
        "ابراهيم" to "إِبْرَاهِيمُ",
        "إبراهيم" to "إِبْرَاهِيمُ",
        "الحجر" to "ٱلْحِجْرُ",
        "النحل" to "ٱلنَّحْلُ",
        "الإسراء" to "ٱلْإِسْرَاءُ",
        "الكهف" to "ٱلْكَهْفُ",
        "مريم" to "مَرْيَمُ",
        "طه" to "طٰهٰ",
        "الأنبياء" to "ٱلْأَنْبِيَاءُ",
        "الحج" to "ٱلْحَجُّ",
        "المؤمنون" to "ٱلْمُؤْمِنُونَ",
        "النور" to "ٱلنُّورُ",
        "الفرقان" to "ٱلْفُرْقَانُ",
        "الشعراء" to "ٱلشُّعَرَاءُ",
        "النمل" to "ٱلنَّمْلُ",
        "القصص" to "ٱلْقَصَصُ",
        "العنكبوت" to "ٱلْعَنْكَبُوتُ",
        "الروم" to "ٱلرُّومُ",
        "لقمان" to "لُقْمَانُ",
        "السجدة" to "ٱلسَّجْدَةُ",
        "الأحزاب" to "ٱلْأَحْزَابُ",
        "سبإ" to "سَبَإٍ",
        "سبأ" to "سَبَأٍ",
        "فاطر" to "فَاطِرٌ",
        "يس" to "يٰسٓ",
        "الصافات" to "ٱلصَّافَّاتُ",
        "ص" to "صٓ",
        "الزمر" to "ٱلزُّمَرُ",
        "غافر" to "غَافِرٌ",
        "فصلت" to "فُصِّلَتْ",
        "الشورى" to "ٱلشُّورَىٰ",
        "الزخرف" to "ٱلزُّخْرُفُ",
        "الدخان" to "ٱلدُّخَانُ",
        "الجاثية" to "ٱلْجَاثِيَةُ",
        "الأحقاف" to "ٱلْأَحْقَافُ",
        "محمد" to "مُحَمَّدٌ",
        "الفتح" to "ٱلْفَتْحُ",
        "الحجرات" to "ٱلْحُجُرَاتُ",
        "ق" to "قٓ",
        "الذاريات" to "ٱلذَّارِيَاتُ",
        "الطور" to "ٱلطُّورُ",
        "النجم" to "ٱلنَّجْمُ",
        "القمر" to "ٱلْقَمَرُ",
        "الرحمن" to "ٱلرَّحْمٰنُ",
        "الواقعة" to "ٱلْوَاقِعَةُ",
        "الحديد" to "ٱلْحَدِيدُ",
        "المجادلة" to "ٱلْمُجَادِلَةُ",
        "الحشر" to "ٱلْحَشْرُ",
        "الممتحنة" to "ٱلْمُمْتَحِنَةُ",
        "الصف" to "ٱلصَّفُّ",
        "الجمعة" to "ٱلْجُمُعَةُ",
        "المنافقون" to "ٱلْمُنَافِقُونَ",
        "التغابن" to "ٱلتَّغَابُنُ",
        "الطلاق" to "ٱلطَّلَاقُ",
        "التحريم" to "ٱلتَّحْرِيمُ",
        "الملك" to "ٱلْمُلْكُ",
        "القلم" to "ٱلْقَلَمُ",
        "الحاقة" to "ٱلْحَاقَّةُ",
        "المعارج" to "ٱلْمَعَارِجُ",
        "نوح" to "نُوحٌ",
        "الجن" to "ٱلْجِنُّ",
        "المزمل" to "ٱلْمُزَّمِّلُ",
        "المدثر" to "ٱلْمُدَّثِّرُ",
        "القيامة" to "ٱلْقِيَامَةُ",
        "الانسان" to "ٱلْإِنْسَانُ",
        "الإنسان" to "ٱلْإِنْسَانُ",
        "المرسلات" to "ٱلْمُرْسَلَاتُ",
        "النبإ" to "ٱلنَّبَإِ",
        "النبأ" to "ٱلنَّبَأُ",
        "النازعات" to "ٱلنَّازِعَاتُ",
        "عبس" to "عَبَسَ",
        "التكوير" to "ٱلتَّكْوِيرُ",
        "الإنفطار" to "ٱلْإِنْفِطَارُ",
        "الانفطار" to "ٱلْإِنْفِطَارُ",
        "المطففين" to "ٱلْمُطَفِّفِينَ",
        "الإنشقاق" to "ٱلْإِنْشِقَاقُ",
        "الانشقاق" to "ٱلْإِنْشِقَاقُ",
        "البروج" to "ٱلْبُرُوجُ",
        "الطارق" to "ٱلطَّارِقُ",
        "الأعلى" to "ٱلْأَعْلَىٰ",
        "الغاشية" to "ٱلْغَاشِيَةُ",
        "الفجر" to "ٱلْفَجْرُ",
        "البلد" to "ٱلْبَلَدُ",
        "الشمس" to "ٱلشَّمْسُ",
        "الليل" to "ٱللَّيْلُ",
        "الضحى" to "ٱلضُّحَىٰ",
        "الشرح" to "ٱلشَّرْحُ",
        "التين" to "ٱلتِّينُ",
        "العلق" to "ٱلْعَلَقُ",
        "القدر" to "ٱلْقَدْرُ",
        "البينة" to "ٱلْبَيِّنَةُ",
        "الزلزلة" to "ٱلزَّلْزَلَةُ",
        "العاديات" to "ٱلْعَادِيَاتُ",
        "القارعة" to "ٱلْقَارِعَةُ",
        "التكاثر" to "ٱلتَّكَاثُرُ",
        "العصر" to "ٱلْعَصْرُ",
        "الهمزة" to "ٱلْهُمَزَةُ",
        "الفيل" to "ٱلْفِيلُ",
        "قريش" to "قُرَيْشٍ",
        "الماعون" to "ٱلْمَاعُونُ",
        "الكوثر" to "ٱلْكَوْثَرُ",
        "الكافرون" to "ٱلْكَافِرُونَ",
        "النصر" to "ٱلنَّصْرُ",
        "المسد" to "ٱلْمَسَدُ",
        "الإخلاص" to "ٱلْإِخْلَاصُ",
        "الفلق" to "ٱلْفَلَقُ",
        "الناس" to "ٱلنَّاسُ"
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

    fun formatSilkDisplay(text: String): String {
        val trimmed = text.trim()
        val mappedSurah = SURAH_NAMES_WITH_HARAKAT[trimmed]
        if (mappedSurah != null) return mappedSurah
        return correctSilkDiacritics(text)
    }

    fun bismillahForScript(script: com.example.data.prefs.ArabicScript): String = when (script) {
        com.example.data.prefs.ArabicScript.INDOPAK -> "بِسۡمِ اللّٰهِ الرَّحۡمٰنِ الرَّحِيۡمِ"
        com.example.data.prefs.ArabicScript.IMLAEI -> "بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ"
        com.example.data.prefs.ArabicScript.UTHMANI -> "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
    }

    fun formatForScript(
        text: String,
        script: com.example.data.prefs.ArabicScript
    ): String {
        val uthmani = formatSilkDisplay(text)
        return when (script) {
            com.example.data.prefs.ArabicScript.UTHMANI -> uthmani
            com.example.data.prefs.ArabicScript.INDOPAK -> toIndoPakScript(uthmani)
            com.example.data.prefs.ArabicScript.IMLAEI -> toImlaeiScript(uthmani)
        }
    }

    /**
     * Converts Uthmani Quranic Arabic to authentic South Asian Indo-Pak / Nastaliq-influenced conventions:
     * - Replaces Madani Alif Wasla (U+0671 ٱ) with standard Alif (U+0627 ا)
     * - Replaces round circle sukun (U+0652 ْ) with classic South Asian Jazm (U+06E1 ۡ)
     * - Strips U+0640 tatweel spacers before dagger alif (ـٰ -> ٰ) and redundant U+06DF silent zeros
     * - Preserves standing zabar (U+0670 ٰ) cleanly without duplicate fatha
     */
    fun toIndoPakScript(input: String): String {
        if (input.isEmpty()) return input
        var s = input
            .replace("\u0640\u0670", "\u0670")
            .replace("\u0671", "\u0627")
            .replace("\u0652", "\u06E1")
            .replace("\u06DF", "")
            .replace("\u06E0", "")
        // Clean redundant fatha before/after standing zabar
        s = s.replace("\u064E\u0670", "\u0670").replace("\u0670\u064E", "\u0670")
        return s
    }

    private val IMLAEI_EXPLICIT_ALIF_ROOTS = listOf(
        Pair("مَٰلِك", "مَالِك"),
        Pair("عَٰلَم", "عَالَم"),
        Pair("صِرَٰط", "صِرَاط"),
        Pair("كِتَٰب", "كِتَاب"),
        Pair("سَمَٰو", "سَمَاو"),
        Pair("عِبَٰد", "عِبَاد"),
        Pair("ظَٰلِم", "ظَالِم"),
        Pair("شَٰكِر", "شَاكِر"),
        Pair("صَٰبِر", "صَابِر"),
        Pair("صَٰدِق", "صَادِق"),
        Pair("غَٰفِر", "غَافِر"),
        Pair("خَٰلِق", "خَالِق"),
        Pair("أَصْحَٰب", "أَصْحَاب"),
        Pair("أَنْهَٰر", "أَنْهَار"),
        Pair("شَيْطَٰن", "شَيْطَان"),
        Pair("بَٰر", "بَار"),
        Pair("قَٰل", "قَال"),
        Pair("وَلَٰكِن", "وَلَكِن"),
        Pair("ذَٰلِك", "ذَلِك"),
        Pair("هَٰذَ", "هَذَ"),
        Pair("الرَّحْمَٰن", "الرَّحْمَن"),
        Pair("رَحْمَٰن", "رَحْمَن")
    )

    /**
     * Converts Uthmani Quranic Arabic to Standard Modern Imla'i Arabic spelling:
     * - Replaces Alif Wasla (ٱ) -> standard Alif (ا)
     * - Uses standard sukun (U+0652 ْ)
     * - Converts classic Rasm Uthmani وٰ -> ا (صَلَوٰة -> صَلَاة) and ىٰ -> ى (عَلَىٰ -> عَلَى)
     * - Strips Uthmani-specific small glyphs & pause annotations
     */
    fun toImlaeiScript(input: String): String {
        if (input.isEmpty()) return input
        var s = input
            .replace("\u0640\u0670", "\u0670")
            .replace("\u0640", "")
            .replace("\u0671", "\u0627")
            .replace("\u06E1", "\u0652")
            .replace(Regex("[\u06D6-\u06DC\u06DF-\u06E0\u06E2-\u06ED]"), "")
            .replace("\u0648\u0670", "\u0627")
            .replace("\u0649\u0670", "\u0649")
        for ((uth, iml) in IMLAEI_EXPLICIT_ALIF_ROOTS) {
            s = s.replace(uth, iml)
        }
        return s
    }
}
