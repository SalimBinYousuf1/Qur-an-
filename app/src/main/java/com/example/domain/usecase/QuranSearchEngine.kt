package com.example.domain.usecase

import com.example.data.quran.SurahEntity
import kotlin.math.min

enum class SuggestionKind {
    AYAH_REF,
    HADITH_REF,
    SURAH,
    PAGE,
    JUZ,
    FAMOUS_VERSE,
    DID_YOU_MEAN,
    TOPIC
}

data class SearchSuggestion(
    val id: String,
    val title: String,
    val subtitle: String,
    val kind: SuggestionKind,
    val queryToApply: String? = null,
    val directSurahId: Int? = null,
    val directAyahNumber: Int? = null,
    val directPage: Int? = null,
    val directJuz: Int? = null,
    val directHadithBookId: String? = null,
    val directHadithNumber: Int? = null
)

data class HadithSearchIntent(
    val bookId: String?,
    val hadithNumber: Int?,
    val textQuery: String = ""
)

data class CuratedVerse(
    val surahId: Int,
    val ayahNumber: Int,
    val title: String,
    val subtitle: String,
    val aliases: List<String>
)

data class SurahMatch(
    val surah: SurahEntity,
    val score: Int,
    val isFuzzy: Boolean
)

data class QueryAnalysis(
    val normalizedRaw: String,
    val hasArabicScript: Boolean,
    val reference: Pair<Int, Int>?,
    val referenceRangeEnd: Int? = null,
    val hadithIntent: HadithSearchIntent? = null,
    val pageJump: Int?,
    val juzJump: Int?,
    val isSajdahQuery: Boolean,
    val surahMatches: List<SurahMatch>,
    val curatedVerses: List<CuratedVerse>,
    val translationKeywords: List<String>,
    val translationSynonyms: List<String>,
    val arabicFallbackTerms: List<String>,
    val didYouMeanSurah: SurahEntity?,
    val suggestions: List<SearchSuggestion>,
    val exactMatch: SearchSuggestion? = null
)

object QuranSearchEngine {

    private data class TopicEntry(
        val label: String,
        val triggers: List<String>,
        val translationTerms: List<String>,
        val arabicTerms: List<String>,
        val anchorVerses: List<Pair<Int, Int>> = emptyList()
    )

    val CURATED_VERSES: List<CuratedVerse> = listOf(
        CuratedVerse(
            surahId = 2,
            ayahNumber = 255,
            title = "Ayatul Kursi (2:255)",
            subtitle = "The Verse of the Throne • Al-Baqarah",
            aliases = listOf("ayatul kursi", "ayat al kursi", "kursi", "throne verse", "verse of the throne", "اية الكرسي", "آية الكرسي")
        ),
        CuratedVerse(
            surahId = 2,
            ayahNumber = 285,
            title = "Amanar-Rasul (2:285)",
            subtitle = "Last two verses of Al-Baqarah",
            aliases = listOf("amanar rasul", "amanarrasul", "last 2 verses", "last two verses", "آمن الرسول")
        ),
        CuratedVerse(
            surahId = 2,
            ayahNumber = 286,
            title = "La Yukallifullahu Nafsan (2:286)",
            subtitle = "Allah does not burden a soul beyond it can bear",
            aliases = listOf("la yukallifullah", "yukallifullahu", "burden a soul", "last verse of baqarah", "لا يكلف الله نفسا")
        ),
        CuratedVerse(
            surahId = 24,
            ayahNumber = 35,
            title = "Ayat an-Noor (24:35)",
            subtitle = "The Verse of Light • An-Nur",
            aliases = listOf("ayat al noor", "ayat an nur", "light verse", "noor verse", "allah is the light", "الله نور السماوات")
        ),
        CuratedVerse(
            surahId = 36,
            ayahNumber = 82,
            title = "Kun Fayakun (36:82)",
            subtitle = "Be, and it is • Ya-Sin",
            aliases = listOf("kun fayakun", "be and it is", "كن فيكون")
        ),
        CuratedVerse(
            surahId = 21,
            ayahNumber = 87,
            title = "Du'a of Prophet Yunus (21:87)",
            subtitle = "La ilaha illa anta subhanaka inni kuntu minaz-zalimin",
            aliases = listOf("la ilaha illa anta", "dua yunus", "yunus dua", "ayate karima", "ayat karima", "لا إله إلا أنت سبحانك")
        ),
        CuratedVerse(
            surahId = 2,
            ayahNumber = 201,
            title = "Rabbana Atina fid-Dunya (2:201)",
            subtitle = "Comprehensive Du'a for good in both worlds",
            aliases = listOf("rabbana atina", "rabbana dua", "hasanah", "ربنا آتنا")
        ),
        CuratedVerse(
            surahId = 20,
            ayahNumber = 114,
            title = "Rabbi Zidni Ilma (20:114)",
            subtitle = "My Lord, increase me in knowledge",
            aliases = listOf("rabbi zidni", "zidni ilma", "knowledge dua", "increase me in knowledge", "رب زدني علما")
        ),
        CuratedVerse(
            surahId = 20,
            ayahNumber = 25,
            title = "Rabbi Ishrah li Sadri (20:25)",
            subtitle = "Du'a of Prophet Musa for ease & clarity",
            aliases = listOf("rabbi ishrah", "ishrah li sadri", "musa dua", "expand my chest", "رب اشرح لي صدري")
        ),
        CuratedVerse(
            surahId = 3,
            ayahNumber = 173,
            title = "Hasbunallahu wa Ni'mal Wakil (3:173)",
            subtitle = "Sufficient for us is Allah",
            aliases = listOf("hasbunallah", "hasbunallahu", "nimal wakil", "sufficient for us", "حسبنا الله")
        ),
        CuratedVerse(
            surahId = 2,
            ayahNumber = 153,
            title = "Innallaha Ma'as-Sabirin (2:153)",
            subtitle = "Seek help through patience and prayer",
            aliases = listOf("maas sabirin", "ma as sabirin", "allah is with the patient", "إن الله مع الصابرين")
        ),
        CuratedVerse(
            surahId = 94,
            ayahNumber = 5,
            title = "Inna Ma'al Usri Yusra (94:5)",
            subtitle = "Verily, with hardship comes ease • Ash-Sharh",
            aliases = listOf("maal usri yusra", "usri yusra", "with hardship comes ease", "after hardship", "ease", "إن مع العسر يسرا")
        ),
        CuratedVerse(
            surahId = 94,
            ayahNumber = 6,
            title = "Inna Ma'al Usri Yusra (94:6)",
            subtitle = "Indeed, with hardship will be ease",
            aliases = listOf("maal usri yusra", "usri yusra", "with hardship comes ease")
        ),
        CuratedVerse(
            surahId = 13,
            ayahNumber = 28,
            title = "Heart Finds Rest in Remembrance (13:28)",
            subtitle = "Ala bi-dhikrillahi tatma'innul qulub",
            aliases = listOf("tatmainnul qulub", "hearts find rest", "peace of heart", "remembrance", "ألا بذكر الله")
        ),
        CuratedVerse(
            surahId = 9,
            ayahNumber = 40,
            title = "La Tahzan Innallaha Ma'ana (9:40)",
            subtitle = "Do not grieve; indeed Allah is with us",
            aliases = listOf("la tahzan", "do not grieve", "grieve not", "لا تحزن")
        ),
        CuratedVerse(
            surahId = 55,
            ayahNumber = 13,
            title = "Fabi Ayyi Ala-i Rabbikuma (55:13)",
            subtitle = "Which of the favors of your Lord would you deny?",
            aliases = listOf("fabi ayyi ala", "which of the favors", "فبأي آلاء")
        ),
        CuratedVerse(
            surahId = 112,
            ayahNumber = 1,
            title = "Qul Huwallahu Ahad (112:1)",
            subtitle = "Surah Al-Ikhlas • Purity of Faith",
            aliases = listOf("qul huwallahu", "qul hu Allah", "1/3 of quran", "قل هو الله أحد")
        ),
        CuratedVerse(
            surahId = 109,
            ayahNumber = 1,
            title = "Al-Kafirun (109:1)",
            subtitle = "First of the 4 Quls",
            aliases = listOf("4 quls", "four quls", "quls")
        ),
        CuratedVerse(
            surahId = 113,
            ayahNumber = 1,
            title = "Al-Falaq (113:1)",
            subtitle = "Qul a'udhu bi-rabbil falaq",
            aliases = listOf("4 quls", "four quls", "quls", "muawwidhat", "a'udhu bi rabbil falaq")
        ),
        CuratedVerse(
            surahId = 114,
            ayahNumber = 1,
            title = "An-Nas (114:1)",
            subtitle = "Qul a'udhu bi-rabbin nas",
            aliases = listOf("4 quls", "four quls", "quls", "muawwidhat", "rabbin nas")
        ),
        CuratedVerse(
            surahId = 96,
            ayahNumber = 1,
            title = "Iqra Bismi Rabbika (96:1)",
            subtitle = "First revelation of the Qur'an",
            aliases = listOf("iqra", "first revelation", "read in the name", "اقرأ باسم ربك")
        ),
        CuratedVerse(
            surahId = 14,
            ayahNumber = 40,
            title = "Du'a of Ibrahim for Prayer (14:40)",
            subtitle = "My Lord, make me an establisher of prayer",
            aliases = listOf("dua ibrahim", "rabbijalni", "establisher of prayer", "رب اجعلني مقيم الصلاة")
        ),
        CuratedVerse(
            surahId = 25,
            ayahNumber = 74,
            title = "Du'a for Righteous Family (25:74)",
            subtitle = "Rabbana hab lana min azwajina...",
            aliases = listOf("rabbana hab lana", "comfort of our eyes", "righteous spouse", "ربنا هب لنا")
        ),
        CuratedVerse(
            surahId = 3,
            ayahNumber = 8,
            title = "Steadfast Hearts Du'a (3:8)",
            subtitle = "Rabbana la tuzigh qulubana",
            aliases = listOf("la tuzigh qulubana", "tuzigh qulubana", "ربنا لا تزغ قلوبنا")
        ),
        CuratedVerse(
            surahId = 1,
            ayahNumber = 1,
            title = "Bismillahir-Rahmanir-Rahim (1:1)",
            subtitle = "Al-Fatiha • Opening of the Qur'an",
            aliases = listOf("bismillah", "ummul kitab", "opening", "بسم الله")
        )
    )

    private val TOPIC_ENTRIES: List<TopicEntry> = listOf(
        TopicEntry(
            label = "Patience & Perseverance",
            triggers = listOf("patience", "patient", "sabr", "sabar", "steadfast", "endure", "perseverance", "صبر"),
            translationTerms = listOf("patient", "patience", "steadfast"),
            arabicTerms = listOf("صبر", "صابر"),
            anchorVerses = listOf(2 to 153, 2 to 45, 3 to 200, 103 to 3)
        ),
        TopicEntry(
            label = "Forgiveness & Repentance",
            triggers = listOf("forgive", "forgiveness", "mafi", "maghfirah", "istighfar", "tawbah", "taubah", "repent", "sin", "guilt", "غفر", "استغفار", "توبة"),
            translationTerms = listOf("forgive", "forgiving", "forgiveness", "repent"),
            arabicTerms = listOf("غفر", "مغفره", "توب"),
            anchorVerses = listOf(39 to 53, 3 to 135, 11 to 90)
        ),
        TopicEntry(
            label = "Mercy & Compassion",
            triggers = listOf("mercy", "merciful", "rehm", "rahmah", "rahman", "rahim", "compassion", "رحمة", "رحم"),
            translationTerms = listOf("mercy", "merciful"),
            arabicTerms = listOf("رحم", "رحمه"),
            anchorVerses = listOf(7 to 156, 6 to 54, 21 to 107)
        ),
        TopicEntry(
            label = "Anxiety, Grief & Peace",
            triggers = listOf("anxiety", "anxious", "stress", "depressed", "depression", "sad", "grief", "worried", "fear", "peace", "tranquility", "calm", "sukoon", "sakina", "hardship", "ease", "قلب", "سكينة"),
            translationTerms = listOf("ease", "tranquility", "grieve", "rest", "peace"),
            arabicTerms = listOf("سكينه", "تطمين", "يسرا"),
            anchorVerses = listOf(13 to 28, 94 to 5, 9 to 40, 2 to 286, 65 to 3)
        ),
        TopicEntry(
            label = "Parents & Kindness",
            triggers = listOf("parents", "mother", "father", "mom", "dad", "walidain", "ami", "abu", "elders", "الوالدين"),
            translationTerms = listOf("parents", "mother", "father"),
            arabicTerms = listOf("والد", "الوالدين"),
            anchorVerses = listOf(17 to 23, 17 to 24, 31 to 14, 46 to 15)
        ),
        TopicEntry(
            label = "Prayer (Salah)",
            triggers = listOf("prayer", "pray", "salah", "salat", "namaz", "sujood", "prostrate", "wudu", "صلاة"),
            translationTerms = listOf("prayer", "establish prayer", "prostrate"),
            arabicTerms = listOf("صلوه", "صلاه"),
            anchorVerses = listOf(2 to 45, 29 to 45, 20 to 14, 14 to 40)
        ),
        TopicEntry(
            label = "Fasting & Ramadan",
            triggers = listOf("fasting", "fast", "ramadan", "roza", "sawm", "siyam", "laylatul qadr", "qadr", "رمضان", "صيام"),
            translationTerms = listOf("fasting", "ramadan", "fast"),
            arabicTerms = listOf("صيام", "صوم", "رمضان"),
            anchorVerses = listOf(2 to 183, 2 to 185, 97 to 1)
        ),
        TopicEntry(
            label = "Charity & Zakat",
            triggers = listOf("charity", "zakat", "zakah", "sadaqah", "poor", "needy", "orphan", "orphans", "donate", "زكاة", "صدقة"),
            translationTerms = listOf("charity", "spend", "zakah", "needy", "orphan"),
            arabicTerms = listOf("زكوه", "صدقه", "ينفقون"),
            anchorVerses = listOf(2 to 261, 2 to 274, 9 to 60)
        ),
        TopicEntry(
            label = "Paradise & Hereafter",
            triggers = listOf("paradise", "jannah", "heaven", "jannat", "hereafter", "akhirah", "جنة"),
            translationTerms = listOf("paradise", "gardens", "eternal"),
            arabicTerms = listOf("جنه", "جنات"),
            anchorVerses = listOf(3 to 133, 55 to 46, 76 to 12)
        ),
        TopicEntry(
            label = "Gratitude & Praise",
            triggers = listOf("gratitude", "grateful", "thank", "thankful", "shukr", "shukar", "alhamdulillah", "praise", "شكر", "الحمد"),
            translationTerms = listOf("grateful", "thankful", "gratitude", "praise"),
            arabicTerms = listOf("شكر", "حمد"),
            anchorVerses = listOf(14 to 7, 1 to 2, 16 to 18)
        ),
        TopicEntry(
            label = "Sustenance & Provision",
            triggers = listOf("rizq", "sustenance", "provision", "wealth", "money", "blessing", "barakah", "trust", "tawakkul", "رزق"),
            translationTerms = listOf("provision", "provide", "sufficient", "rely"),
            arabicTerms = listOf("رزق", "توكل"),
            anchorVerses = listOf(65 to 2, 65 to 3, 11 to 6, 51 to 58)
        ),
        TopicEntry(
            label = "Knowledge & Wisdom",
            triggers = listOf("knowledge", "wisdom", "ilm", "hikmah", "learn", "ponder", "reflect", "tadabbur", "علم", "حكمة"),
            translationTerms = listOf("knowledge", "wisdom", "understand"),
            arabicTerms = listOf("علم", "حكمه"),
            anchorVerses = listOf(20 to 114, 39 to 9, 96 to 1, 2 to 269)
        ),
        TopicEntry(
            label = "Marriage & Family",
            triggers = listOf("marriage", "marry", "nikah", "spouse", "wife", "husband", "family", "children", "نكاح", "أزواج"),
            translationTerms = listOf("spouses", "mates", "marry", "children"),
            arabicTerms = listOf("ازواج", "نكاح"),
            anchorVerses = listOf(30 to 21, 25 to 74, 2 to 187)
        ),
        // Phonetic Arabic Prophet names -> English translation equivalents
        TopicEntry(
            label = "Prophet Musa (Moses)",
            triggers = listOf("musa", "moosa", "moses"),
            translationTerms = listOf("Moses"),
            arabicTerms = listOf("موسي"),
            anchorVerses = listOf(20 to 9, 28 to 7)
        ),
        TopicEntry(
            label = "Prophet Ibrahim (Abraham)",
            triggers = listOf("ibrahim", "ibraheem", "abraham"),
            translationTerms = listOf("Abraham"),
            arabicTerms = listOf("ابراهيم"),
            anchorVerses = listOf(2 to 124, 14 to 35)
        ),
        TopicEntry(
            label = "Prophet Yusuf (Joseph)",
            triggers = listOf("yusuf", "yousuf", "joseph"),
            translationTerms = listOf("Joseph"),
            arabicTerms = listOf("يوسف"),
            anchorVerses = listOf(12 to 4)
        ),
        TopicEntry(
            label = "Prophet Isa (Jesus) & Maryam",
            triggers = listOf("isa", "eesa", "jesus", "mariam", "maryam", "mary"),
            translationTerms = listOf("Jesus", "Mary"),
            arabicTerms = listOf("عيسي", "مريم"),
            anchorVerses = listOf(3 to 45, 19 to 16)
        ),
        TopicEntry(
            label = "Prophet Nuh (Noah)",
            triggers = listOf("nuh", "nooh", "noah"),
            translationTerms = listOf("Noah"),
            arabicTerms = listOf("نوح"),
            anchorVerses = listOf(71 to 1, 11 to 25)
        ),
        TopicEntry(
            label = "Prophet Dawud & Sulaiman",
            triggers = listOf("dawud", "dawood", "david", "sulaiman", "solomon"),
            translationTerms = listOf("David", "Solomon"),
            arabicTerms = listOf("داوود", "سليمان"),
            anchorVerses = listOf(27 to 15, 38 to 17)
        ),
        TopicEntry(
            label = "Prophet Muhammad (SAW)",
            triggers = listOf("muhammad", "mohammad", "mohammed", "ahmad", "rasulullah"),
            translationTerms = listOf("Muhammad"),
            arabicTerms = listOf("محمد"),
            anchorVerses = listOf(33 to 40, 48 to 29, 3 to 144)
        ),
        TopicEntry(
            label = "Rabbana Du'as",
            triggers = listOf("dua", "duas", "rabbana", "supplication", "supplicate", "دعاء", "ربنا"),
            translationTerms = listOf("Our Lord"),
            arabicTerms = listOf("ربنا"),
            anchorVerses = listOf(2 to 201, 2 to 286, 3 to 8, 25 to 74, 14 to 40)
        )
    )

    private val SURAH_EXTRA_ALIASES: Map<Int, List<String>> = mapOf(
        1 to listOf("fatiha", "fatiah", "fateha", "opening", "ummul kitab", "alhamd", "surah 1"),
        2 to listOf("baqarah", "baqra", "bakarah", "cow", "kursi"),
        3 to listOf("imran", "aal imran", "ale imran", "aal e imran"),
        4 to listOf("nisa", "nisaa", "women"),
        5 to listOf("maidah", "maida", "table spread"),
        9 to listOf("tawbah", "tawba", "tauba", "baraah", "repentance"),
        12 to listOf("yusuf", "yousuf", "joseph"),
        14 to listOf("ibrahim", "ibraheem", "abraham"),
        18 to listOf("kahf", "kahaf", "cave", "friday surah", "jumuah surah"),
        19 to listOf("maryam", "mariam", "mary"),
        20 to listOf("taha", "ta ha"),
        24 to listOf("nur", "noor", "light"),
        32 to listOf("sajdah", "sajda", "prostration"),
        36 to listOf("yasin", "yaseen", "ya sin", "heart of quran"),
        55 to listOf("rahman", "rehman", "beneficent", "most merciful"),
        56 to listOf("waqiah", "waqia", "waqi'ah", "inevitable", "event"),
        67 to listOf("mulk", "tabarak", "sovereignty", "dominion"),
        73 to listOf("muzzammil", "muzammil", "muzamil"),
        74 to listOf("muddaththir", "mudassir", "muddassir"),
        78 to listOf("naba", "nabaa", "amma"),
        87 to listOf("ala", "a'la", "sabbihisma"),
        93 to listOf("duha", "zuha", "morning brightness"),
        94 to listOf("sharh", "inshirah", "alam nashrah", "relief"),
        97 to listOf("qadr", "inna anzalnahu", "night of decree", "power"),
        103 to listOf("asr", "wal asr", "time"),
        108 to listOf("kawthar", "kauthar", "kawsar", "abundance"),
        109 to listOf("kafirun", "kafiroon", "disbelievers"),
        110 to listOf("nasr", "iza ja", "victory"),
        112 to listOf("ikhlas", "ekhlas", "qul huwallah", "sincerity", "purity"),
        113 to listOf("falaq", "falak", "daybreak", "dawn"),
        114 to listOf("nas", "naas", "mankind")
    )

    val POPULAR_STARTER_QUERIES: List<Pair<String, String>> = listOf(
        "2:255" to "Verse 2:255",
        "Surah Al-Kahf" to "Surah 18",
        "Surah Ya-Sin" to "Surah 36",
        "Surah Ar-Rahman" to "Surah 55",
        "Surah Al-Mulk" to "Surah 67",
        "Page 1" to "Mushaf start",
        "Juz 30" to "Juz Amma",
        "Sajdah Verses" to "Prostration"
    )

    val TOPIC_STARTER_CHIPS: List<String> = listOf(
        "Patience",
        "Forgiveness",
        "Mercy",
        "Anxiety & Peace",
        "Parents",
        "Prayer",
        "Charity",
        "Paradise",
        "Knowledge",
        "Gratitude"
    )

    fun toLatinDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '\u0660'..'\u0669' -> sb.append(('0'.code + (ch.code - '\u0660'.code)).toChar())
                in '\u06F0'..'\u06F9' -> sb.append(('0'.code + (ch.code - '\u06F0'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun normalizeLatin(input: String): String {
        val asciiDigits = toLatinDigits(input).lowercase().trim()
        val stripped = asciiDigits
            .replace(Regex("^(surah|sura|surat|chapter)\\s+"), "")
            .replace(Regex("\\b(al|ul|ur|ar|as|ash|at|an|ad|az|el)[\\-\\s']?"), "")
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return stripped
    }

    fun phoneticKey(input: String): String {
        return normalizeLatin(input)
            .replace(" ", "")
            .replace("kh", "k")
            .replace("gh", "g")
            .replace("dh", "z")
            .replace("th", "s")
            .replace("ph", "f")
            .replace("sh", "s")
            .replace("q", "k")
            .replace("oo", "u")
            .replace("ou", "u")
            .replace("ee", "i")
            .replace("aa", "a")
            .replace("ah", "a")
            .replace(Regex("(.)\\1+"), "$1")
    }

    fun containsArabicScript(text: String): Boolean =
        text.any { it in '\u0600'..'\u06FF' || it in '\u0750'..'\u077F' }

    fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }

    fun analyze(
        rawQuery: String,
        surahs: List<SurahEntity>,
        maxPage: Int = 604,
        minPage: Int = 1,
        surahPageProvider: ((Int) -> Int)? = null
    ): QueryAnalysis {
        val cleaned = toLatinDigits(rawQuery).trim()
        val lower = cleaned.lowercase()
        val hasArabic = containsArabicScript(cleaned)

        val pageJump = parsePageJump(lower, maxPage, minPage)
        val juzJump = parseJuzJump(lower)
        val referenceWithEnd = parseVerseReferenceWithRange(cleaned, surahs)
        val reference = referenceWithEnd?.let { it.first to it.second }
        val referenceRangeEnd = referenceWithEnd?.third
        val hadithIntent = parseHadithReference(cleaned)
        val isSajdah = lower.contains("sajdah") || lower.contains("sajda") ||
            lower.contains("sujood") || lower.contains("prostrat") || lower.contains("tilawat") ||
            cleaned.contains("سجدة") || cleaned.contains("سجدہ") || cleaned.contains("سجدے") ||
            cleaned.contains("सजदा")

        val surahMatches = if (hadithIntent == null && (cleaned.length >= 2 || cleaned.toIntOrNull() != null)) {
            matchSurahs(cleaned, surahs)
        } else {
            emptyList()
        }

        val rawWords = if (hasArabic) {
            emptyList()
        } else {
            lower.replace(Regex("[^a-z0-9\\s]"), " ")
                .split(Regex("\\s+"))
                .filter { it.length >= 2 && it !in STOP_WORDS }
                .distinct()
        }

        // Smart search / predefined verse fallbacks (e.g. Ayatul Kursi on partial substrings) removed:
        // only return real matches for what the user actually typed.
        val allCurated: List<CuratedVerse> = emptyList()
        val matchedTopics: List<TopicEntry> = emptyList()
        val synonyms: List<String> = emptyList()
        val arabicFallbacks: List<String> = emptyList()
        val didYouMeanSurah = surahMatches.firstOrNull { it.isFuzzy }?.surah

        val suggestions = buildSuggestions(
            cleaned = cleaned,
            surahs = surahs,
            reference = reference,
            hadithIntent = hadithIntent,
            pageJump = pageJump,
            juzJump = juzJump,
            isSajdah = isSajdah,
            surahMatches = surahMatches,
            curatedVerses = allCurated,
            matchedTopics = matchedTopics,
            maxPage = maxPage,
            minPage = minPage,
            surahPageProvider = surahPageProvider
        )

        val isStandaloneNumber = cleaned.toIntOrNull() != null
        val exactMatch: SearchSuggestion? = if (isStandaloneNumber) {
            null
        } else {
            val topSurah = surahMatches.firstOrNull()
            val secondSurah = surahMatches.getOrNull(1)
            val isExactSurah = topSurah != null && !topSurah.isFuzzy && (
                topSurah.score >= 92 ||
                    (topSurah.score >= 88 && (secondSurah == null || topSurah.score - secondSurah.score >= 10))
                )
            when {
                reference != null -> suggestions.firstOrNull { it.kind == SuggestionKind.AYAH_REF }
                hadithIntent != null && hadithIntent.bookId != null && hadithIntent.hadithNumber != null ->
                    suggestions.firstOrNull { it.kind == SuggestionKind.HADITH_REF }
                pageJump != null -> suggestions.firstOrNull { it.kind == SuggestionKind.PAGE }
                juzJump != null -> suggestions.firstOrNull { it.kind == SuggestionKind.JUZ }
                isExactSurah -> suggestions.firstOrNull {
                    it.kind == SuggestionKind.SURAH && it.directSurahId == topSurah!!.surah.id
                }
                else -> null
            }
        }

        return QueryAnalysis(
            normalizedRaw = cleaned,
            hasArabicScript = hasArabic,
            reference = reference,
            referenceRangeEnd = referenceRangeEnd,
            hadithIntent = hadithIntent,
            pageJump = pageJump,
            juzJump = juzJump,
            isSajdahQuery = isSajdah,
            surahMatches = surahMatches,
            curatedVerses = allCurated,
            translationKeywords = rawWords,
            translationSynonyms = synonyms,
            arabicFallbackTerms = arabicFallbacks,
            didYouMeanSurah = didYouMeanSurah,
            suggestions = suggestions,
            exactMatch = exactMatch
        )
    }

    private fun parsePageJump(lower: String, maxPage: Int = 604, minPage: Int = 1): Int? {
        val stripped = lower
            .replace(Regex("^(?:go\\s+to|open|jump\\s+to|show|read|turn\\s+to|flip\\s+to|find|goto)\\s+"), "")
            .trim()
        val m = Regex("^(?:page|pg|p\\.?|safha|safah|صفحة|صفحہ|صفحه|पृष्ठ|सफा|پہج)\\s*(?:no\\.?\\s*|number\\s*|#|num\\.?\\s*)?(\\d{1,3})$")
            .matchEntire(stripped)
        if (m != null) {
            val n = m.groupValues[1].toIntOrNull() ?: return null
            if (n in minPage..maxPage) return n
        }
        return null
    }

    private fun parseJuzJump(lower: String): Int? {
        val stripped = lower
            .replace(Regex("^(?:go\\s+to|open|jump\\s+to|show|read|find|goto)\\s+"), "")
            .trim()
        if ((stripped.contains("amma") || stripped.contains("عم")) &&
            (stripped.contains("juz") || stripped.contains("para") || stripped.contains("sipara") ||
                stripped.contains("پارہ") || stripped.contains("جزء"))
        ) {
            return 30
        }
        if (Regex("^(?:last|final)\\s+(?:juz|juzz|para|parah|sipara|siparah)$").matches(stripped)) return 30
        if (Regex("^(?:first|1st|opening)\\s+(?:juz|juzz|para|parah|sipara|siparah)$").matches(stripped)) return 1
        val m = Regex("^(?:juz|juzz|juz'|juze|para|parah|sipara|siparah|sp|part|الجزء|جزء|پارہ|پاره|سپارہ|سپاره|पारा|सुपारा)\\s*(?:no\\.?\\s*|number\\s*|#|num\\.?\\s*)?(\\d{1,2})$")
            .matchEntire(stripped)
        if (m != null) {
            val n = m.groupValues[1].toIntOrNull() ?: return null
            if (n in 1..30) return n
        }
        return null
    }

    internal fun parseVerseReference(cleaned: String, surahs: List<SurahEntity>): Pair<Int, Int>? =
        parseVerseReferenceWithRange(cleaned, surahs)?.let { it.first to it.second }

    private fun parseVerseReferenceWithRange(cleaned: String, surahs: List<SurahEntity>): Triple<Int, Int, Int>? {
        val normalizedInput = toLatinDigits(cleaned).trim()
        if (normalizedInput.isEmpty()) return null
        val lower = normalizedInput.lowercase()

        fun validate(surahId: Int, ayahStart: Int, ayahEnd: Int? = null): Triple<Int, Int, Int>? {
            if (surahId !in 1..114 || ayahStart < 1) return null
            val maxAyah = surahs.firstOrNull { it.id == surahId }?.ayahCount ?: 286
            if (ayahStart > maxAyah) return null
            val endClamped = (ayahEnd ?: ayahStart).coerceIn(ayahStart, maxAyah)
            return Triple(surahId, ayahStart, endClamped)
        }

        val strippedLower = lower
            .replace(Regex("^(?:go\\s+to|open|jump\\s+to|show|read|find|goto|please|plz)\\s+"), "")
            .trim()

        // 1) Compact & symbolic numeric references:
        // "2:255", "2.255", "2/255", "2-255", "2,255", "2|255", "2 255", "2:285 to 286",
        // "[2:255]", "(2:255)", "#2:255", "q2:255", "quran 2:255", "s2:255", "s2a255", "2:285-286"
        val compactRegex = Regex(
            "^(?:[\\[(#]|q(?:uran)?\\.?\\s*|s\\.?\\s*)?(\\d{1,3})\\s*(?:[:：./\\-,|\\s]|a|v)\\s*#?(\\d{1,3})(?:\\s*(?:[-–—]|to)\\s*(\\d{1,3}))?[\\])]?$"
        )
        compactRegex.matchEntire(strippedLower)?.let { m ->
            val s = m.groupValues[1].toIntOrNull()
            val a = m.groupValues[2].toIntOrNull()
            val end = m.groupValues[3].toIntOrNull()
            if (s != null && a != null) {
                validate(s, a, end)?.let { return it }
            }
        }

        // 2) Verbose numeric forward:
        // "surah 2 ayah 255", "surah #2 verse #255", "ch 2 v 255", "سورة 2 آية 255", "سورہ 2 آیت 255"
        val verboseNumeric = Regex(
            "^(?:surah|sura|surat|ch|chapter|سورة|سوره|سورہ|سورۃ)\\s*(?:no\\.?\\s*|number\\s*|#)?(\\d{1,3})\\s*(?:ayah|ayat|aya|aayat|verse|ver|v|a|آية|اية|آیت|ايت|[:：./\\-,|\\s])+\\s*(?:no\\.?\\s*|#)?(\\d{1,3})(?:\\s*(?:[-–—]|to)\\s*(\\d{1,3}))?$"
        )
        verboseNumeric.matchEntire(strippedLower)?.let { m ->
            val s = m.groupValues[1].toIntOrNull()
            val a = m.groupValues[2].toIntOrNull()
            val end = m.groupValues[3].toIntOrNull()
            if (s != null && a != null) {
                validate(s, a, end)?.let { return it }
            }
        }

        // 3) Reversed ayah-first format:
        // "ayah 255 of baqarah", "verse 255 surah 2", "ayat 13 in rahman", "آية 255 سورة البقرة", "آیت 255 سورہ البقرہ"
        val reversedRegex = Regex(
            "^(?:ayah|ayat|aya|aayat|verse|ver|v|a|آية|اية|آیت|ايت)\\s*(?:no\\.?\\s*|number\\s*|#)?(\\d{1,3})(?:\\s*(?:[-–—]|to)\\s*(\\d{1,3}))?\\s+(?:(?:of|in|from|on|من|في|کی|کا)\\s+)?(?:(?:surah|sura|surat|ch|chapter|سورة|سوره|سورہ|سورۃ)\\s*(?:no\\.?\\s*|#)?)?(.+?)$"
        )
        reversedRegex.matchEntire(strippedLower)?.let { m ->
            val ayahNum = m.groupValues[1].toIntOrNull()
            val ayahEnd = m.groupValues[2].toIntOrNull()
            val targetSurahRaw = m.groupValues[3].trim()
            if (ayahNum != null && !NON_SURAH_KEYWORDS.contains(targetSurahRaw)) {
                val numericSurah = targetSurahRaw.toIntOrNull()
                if (numericSurah != null) {
                    validate(numericSurah, ayahNum, ayahEnd)?.let { return it }
                } else {
                    val matched = matchSurahs(targetSurahRaw, surahs).firstOrNull()
                    if (matched != null) {
                        validate(matched.surah.id, ayahNum, ayahEnd)?.let { return it }
                    }
                }
            }
        }

        // 4) Positional start/middle/end of surah:
        // "last ayah of baqarah", "first verse of yasin", "middle ayah of baqarah", "2nd last ayah of baqarah"
        val ordinalRegex = Regex(
            "^(last|final|end|closing|first|opening|start|1st|middle|mid|center|centre|half|آخری|اخری|پہلی|पहली|आखिरी)\\s+(?:ayah|ayat|aya|aayat|verse|آية|اية|آیت)?\\s*(?:(?:of|in|from|من|کی|کا)\\s+)?(.+?)$"
        )
        ordinalRegex.matchEntire(strippedLower)?.let { m ->
            val pos = m.groupValues[1]
            val surahPart = m.groupValues[2].trim()
            val matched = matchSurahs(surahPart, surahs).firstOrNull()
            if (matched != null) {
                val targetAyah = when (pos) {
                    "last", "final", "end", "closing", "آخری", "اخری", "आखिरी" -> matched.surah.ayahCount
                    "middle", "mid", "center", "centre", "half" -> ((matched.surah.ayahCount + 1) / 2).coerceAtLeast(1)
                    else -> 1
                }
                validate(matched.surah.id, targetAyah, targetAyah)?.let { return it }
            }
        }

        // 5) Named Surah + separator / ayah keyword + number:
        // "baqarah 255", "baqarah:255", "surah al-baqarah ayah 255", "البقرة 255", "سورة البقرة:٢٥٥", "baqarah 285 to 286"
        val namedRegex = Regex(
            "^(.+?)(?:\\s*(?:[:：./\\-,|]|#|(?:ayah|ayat|aya|aayat|verse|ver|v|a|آية|اية|آیت|ايت)\\s*(?:no\\.?\\s*|number\\s*|#)?)\\s*|\\s+)(\\d{1,3})(?:\\s*(?:[-–—]|to)\\s*(\\d{1,3}))?$"
        )
        namedRegex.matchEntire(normalizedInput.replace(Regex("^(?:go\\s+to|open|jump\\s+to|show|read|find|goto|please)\\s+", RegexOption.IGNORE_CASE), "").trim())?.let { m ->
            val prefix = m.groupValues[1].trim()
            val ayahNum = m.groupValues[2].toIntOrNull()
            val ayahEnd = m.groupValues[3].toIntOrNull()
            val prefixLow = prefix.lowercase()
            if (ayahNum != null &&
                prefix.isNotEmpty() &&
                prefixLow !in NON_SURAH_KEYWORDS &&
                !HADITH_BOOK_ALIASES.any { (alias, _) ->
                    prefixLow == alias || prefixLow.startsWith("$alias ") || prefixLow.endsWith(" $alias")
                }
            ) {
                val matched = matchSurahs(prefix, surahs).firstOrNull()
                if (matched != null) {
                    validate(matched.surah.id, ayahNum, ayahEnd)?.let { return it }
                }
            }
        }
        return null
    }

    internal fun parseHadithReference(raw: String): HadithSearchIntent? {
        val cleaned = toLatinDigits(raw).trim()
        if (cleaned.isEmpty()) return null
        val lower = cleaned.lowercase()

        fun resolveBookAlias(text: String): String? {
            val norm = text.lowercase()
                .replace(Regex("[\\-_'’.]"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            for ((alias, bookId) in HADITH_BOOK_ALIASES_SORTED) {
                if (norm == alias || norm.contains(alias)) return bookId
            }
            return null
        }

        // 1) Reversed: "hadith 1 of bukhari", "hadees #52 in muslim", "حديث 1 البخاري"
        val reversedHadith = Regex(
            "^(?:hadith|hadees|hadis|h|حديث)\\s*(?:no\\.?\\s*|number\\s*|#|:)?\\s*(\\d{1,5})\\s+(?:(?:of|in|from|في|من)\\s+)?(.+?)$"
        )
        reversedHadith.matchEntire(lower)?.let { m ->
            val num = m.groupValues[1].toIntOrNull()
            val bookPart = m.groupValues[2].trim()
            val bookId = resolveBookAlias(bookPart)
            if (num != null && num > 0 && bookId != null) {
                return HadithSearchIntent(bookId = bookId, hadithNumber = num)
            }
        }

        // 2) Book + number: "bukhari 1", "sahih bukhari #5027", "muslim:5", "nawawi - 12", "البخاري 1"
        val bookNumRegex = Regex(
            "^(.+?)(?:\\s*(?:[:：./\\-,|#]|(?:hadith|hadees|hadis|no\\.?|number|حديث)\\s*#?)\\s*|\\s+)(\\d{1,5})$"
        )
        bookNumRegex.matchEntire(cleaned)?.let { m ->
            val prefix = m.groupValues[1].trim()
            val num = m.groupValues[2].toIntOrNull()
            val bookId = resolveBookAlias(prefix)
            if (bookId != null && num != null && num > 0) {
                return HadithSearchIntent(bookId = bookId, hadithNumber = num)
            }
        }

        // 3) Generic explicit hadith number: "hadith 42", "hadees #12", "hadis 7", "#42", "حديث 5"
        val genericHadithNum = Regex(
            "^(?:(?:hadith|hadees|hadis|h|حديث)\\s*(?:no\\.?\\s*|number\\s*|#|:)?|#)\\s*(\\d{1,5})$"
        )
        genericHadithNum.matchEntire(lower)?.let { m ->
            val num = m.groupValues[1].toIntOrNull()
            if (num != null && num > 0) {
                return HadithSearchIntent(bookId = null, hadithNumber = num)
            }
        }

        // 4) Book alias + text keywords OR exact book alias alone (e.g. "bukhari intentions", "sahih muslim")
        val normLower = lower
            .replace(Regex("[\\-_'’.]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        for ((alias, bookId) in HADITH_BOOK_ALIASES_SORTED) {
            if (normLower == alias) {
                return HadithSearchIntent(bookId = bookId, hadithNumber = null, textQuery = "")
            }
            if (normLower.startsWith("$alias ") || normLower.endsWith(" $alias")) {
                val remainder = normLower.removePrefix(alias).removeSuffix(alias).trim()
                return HadithSearchIntent(bookId = bookId, hadithNumber = null, textQuery = remainder)
            }
        }

        return null
    }

    internal fun matchSurahs(query: String, surahs: List<SurahEntity>): List<SurahMatch> {
        val cleaned = toLatinDigits(query).trim()
            .replace(Regex("^(?:go\\s+to|open|jump\\s+to|show|read|find|goto|please)\\s+", RegexOption.IGNORE_CASE), "")
            .replace(Regex("^(?:surah|sura|surat|chapter|ch|سورة|سوره|سورہ|سورۃ)\\s+", RegexOption.IGNORE_CASE), "")
            .trim()
        val numeric = cleaned.removePrefix("surah").removePrefix("sura").trim().toIntOrNull()
        if (numeric != null && numeric in 1..114) {
            val exact = surahs.firstOrNull { it.id == numeric }
            if (exact != null) return listOf(SurahMatch(exact, score = 100, isFuzzy = false))
        }

        val normQ = normalizeLatin(cleaned)
        val phonQ = phoneticKey(cleaned)
        val normArQ = ArabicNormalizer.normalize(cleaned)

        val scored = mutableListOf<SurahMatch>()
        for (s in surahs) {
            val translitNorm = normalizeLatin(s.nameTransliteration)
            val engNorm = normalizeLatin(s.nameEnglish)
            val arNorm = ArabicNormalizer.normalize(s.nameArabic)
            val aliases = SURAH_EXTRA_ALIASES[s.id].orEmpty()

            var bestScore = 0
            var fuzzy = false

            if (normQ.isNotEmpty()) {
                when {
                    translitNorm == normQ || engNorm == normQ -> bestScore = 100
                    aliases.any { normalizeLatin(it) == normQ } -> bestScore = 96
                    translitNorm.startsWith(normQ) || engNorm.startsWith(normQ) -> bestScore = 88
                    aliases.any { normalizeLatin(it).startsWith(normQ) } -> bestScore = 84
                    translitNorm.contains(normQ) || engNorm.contains(normQ) -> bestScore = 76
                    aliases.any { normalizeLatin(it).contains(normQ) } -> bestScore = 72
                }
            }

            if (bestScore == 0 && normArQ.isNotEmpty() && containsArabicScript(cleaned)) {
                when {
                    arNorm == normArQ -> bestScore = 100
                    arNorm.startsWith(normArQ) -> bestScore = 88
                    arNorm.contains(normArQ) -> bestScore = 74
                }
            }

            if (bestScore == 0 && phonQ.length >= 3) {
                val candKeys = buildList {
                    add(phoneticKey(s.nameTransliteration))
                    add(phoneticKey(s.nameEnglish))
                    aliases.forEach { add(phoneticKey(it)) }
                }
                for (ck in candKeys) {
                    if (ck == phonQ) {
                        bestScore = 90
                        fuzzy = translitNorm != normQ
                        break
                    }
                    if (ck.startsWith(phonQ) && phonQ.length >= 3) {
                        bestScore = maxOf(bestScore, 70)
                    }
                    val dist = levenshtein(phonQ, ck)
                    val maxDist = if (phonQ.length >= 6) 2 else 1
                    if (dist <= maxDist) {
                        bestScore = maxOf(bestScore, 64 - dist * 8)
                        fuzzy = true
                    }
                }
            }

            if (bestScore > 0) {
                scored.add(SurahMatch(s, bestScore, fuzzy))
            }
        }
        return scored.sortedWith(compareByDescending<SurahMatch> { it.score }.thenBy { it.surah.id }).take(5)
    }

    private fun buildSuggestions(
        cleaned: String,
        surahs: List<SurahEntity>,
        reference: Pair<Int, Int>?,
        hadithIntent: HadithSearchIntent?,
        pageJump: Int?,
        juzJump: Int?,
        isSajdah: Boolean,
        surahMatches: List<SurahMatch>,
        curatedVerses: List<CuratedVerse>,
        matchedTopics: List<TopicEntry>,
        maxPage: Int = 604,
        minPage: Int = 1,
        surahPageProvider: ((Int) -> Int)? = null
    ): List<SearchSuggestion> {
        val out = mutableListOf<SearchSuggestion>()

        if (reference != null) {
            val s = surahs.firstOrNull { it.id == reference.first }
            val label = s?.nameTransliteration ?: "Surah ${reference.first}"
            out += SearchSuggestion(
                id = "ref_${reference.first}_${reference.second}",
                title = "Open $label ${reference.first}:${reference.second}",
                subtitle = "Direct Ayah Reference",
                kind = SuggestionKind.AYAH_REF,
                directSurahId = reference.first,
                directAyahNumber = reference.second
            )
        }

        if (hadithIntent != null) {
            val bookTitle = hadithIntent.bookId?.let { HADITH_BOOK_TITLES[it] }
            when {
                hadithIntent.bookId != null && hadithIntent.hadithNumber != null -> {
                    out += SearchSuggestion(
                        id = "hadith_${hadithIntent.bookId}_${hadithIntent.hadithNumber}",
                        title = "Open ${bookTitle ?: hadithIntent.bookId} #${hadithIntent.hadithNumber}",
                        subtitle = "Direct Hadith Reference",
                        kind = SuggestionKind.HADITH_REF,
                        directHadithBookId = hadithIntent.bookId,
                        directHadithNumber = hadithIntent.hadithNumber
                    )
                }
                hadithIntent.bookId != null -> {
                    out += SearchSuggestion(
                        id = "hadith_book_${hadithIntent.bookId}",
                        title = "Open ${bookTitle ?: hadithIntent.bookId}",
                        subtitle = if (hadithIntent.textQuery.isNotBlank()) "Search \"${hadithIntent.textQuery}\"" else "Browse Hadith Collection",
                        kind = SuggestionKind.HADITH_REF,
                        directHadithBookId = hadithIntent.bookId
                    )
                }
                hadithIntent.hadithNumber != null -> {
                    out += SearchSuggestion(
                        id = "hadith_num_${hadithIntent.hadithNumber}",
                        title = "Find Hadith #${hadithIntent.hadithNumber}",
                        subtitle = "Search across all Hadith collections",
                        kind = SuggestionKind.HADITH_REF,
                        directHadithNumber = hadithIntent.hadithNumber
                    )
                }
            }
        }

        val standaloneInt = cleaned.toIntOrNull()
        val pageRangeLabel = if (minPage > 1) "$minPage–$maxPage" else "of $maxPage"
        if (pageJump != null) {
            out += SearchSuggestion(
                id = "page_$pageJump",
                title = "Open Page $pageJump",
                subtitle = "Jump straight to Mushaf page $pageJump $pageRangeLabel",
                kind = SuggestionKind.PAGE,
                directPage = pageJump
            )
        } else if (standaloneInt != null && standaloneInt > 0) {
            if (standaloneInt in minPage..maxPage) {
                out += SearchSuggestion(
                    id = "page_$standaloneInt",
                    title = "Page $standaloneInt",
                    subtitle = "Jump to Mushaf page $standaloneInt $pageRangeLabel",
                    kind = SuggestionKind.PAGE,
                    directPage = standaloneInt
                )
            }
            if (standaloneInt in 1..30) {
                out += SearchSuggestion(
                    id = "juz_$standaloneInt",
                    title = "Juz $standaloneInt",
                    subtitle = "Open Juz $standaloneInt",
                    kind = SuggestionKind.JUZ,
                    directJuz = standaloneInt
                )
            }
            if (hadithIntent == null) {
                out += SearchSuggestion(
                    id = "hadith_num_$standaloneInt",
                    title = "Hadith #$standaloneInt",
                    subtitle = "Search Hadith number $standaloneInt",
                    kind = SuggestionKind.HADITH_REF,
                    directHadithNumber = standaloneInt
                )
            }
        }

        if (juzJump != null) {
            out += SearchSuggestion(
                id = "juz_$juzJump",
                title = "Open Juz $juzJump",
                subtitle = if (juzJump == 30) "Juz Amma (Surah An-Naba to An-Nas)" else "Start of Juz $juzJump",
                kind = SuggestionKind.JUZ,
                directJuz = juzJump
            )
        }

        for (match in surahMatches.take(3)) {
            val s = match.surah
            val displayPage = surahPageProvider?.invoke(s.id) ?: s.startPage
            out += SearchSuggestion(
                id = "surah_${s.id}",
                title = if (match.isFuzzy) "Did you mean Surah ${s.nameTransliteration}?" else "Surah ${s.nameTransliteration} (${s.id})",
                subtitle = "${s.nameEnglish} • ${s.ayahCount} verses • Page $displayPage",
                kind = if (match.isFuzzy) SuggestionKind.DID_YOU_MEAN else SuggestionKind.SURAH,
                queryToApply = if (match.isFuzzy) s.nameTransliteration else null,
                directSurahId = s.id,
                directAyahNumber = 1,
                directPage = displayPage
            )
        }

        if (isSajdah) {
            out += SearchSuggestion(
                id = "topic_sajdah",
                title = "Sajdah Verses (15 Ayahs)",
                subtitle = "All verses of prostration in the Qur'an",
                kind = SuggestionKind.TOPIC,
                queryToApply = "Sajdah Verses"
            )
        }

        for (cv in curatedVerses.take(4)) {
            if (reference != null && cv.surahId == reference.first && cv.ayahNumber == reference.second) continue
            out += SearchSuggestion(
                id = "cv_${cv.surahId}_${cv.ayahNumber}",
                title = cv.title,
                subtitle = cv.subtitle,
                kind = SuggestionKind.FAMOUS_VERSE,
                directSurahId = cv.surahId,
                directAyahNumber = cv.ayahNumber
            )
        }

        for (topic in matchedTopics.take(2)) {
            out += SearchSuggestion(
                id = "topic_${topic.label}",
                title = topic.label,
                subtitle = "Related verses & guidance",
                kind = SuggestionKind.TOPIC,
                queryToApply = topic.label
            )
        }

        val ordered = out.distinctBy { it.id }
        val isAmbiguous = standaloneInt != null || (reference == null && pageJump == null && juzJump == null)
        return if (isAmbiguous) {
            ordered.sortedBy { ambiguousSuggestionRank(it.kind) }.take(8)
        } else {
            ordered.take(8)
        }
    }

    /**
     * Explicit ranking order for ambiguous search suggestions (when no single exact match exists):
     * Page number -> Surah -> Juz number -> Ayah ref -> Hadith ref -> Famous verse -> Topic -> Did you mean.
     */
    internal fun ambiguousSuggestionRank(kind: SuggestionKind): Int = when (kind) {
        SuggestionKind.PAGE -> 0
        SuggestionKind.SURAH -> 1
        SuggestionKind.JUZ -> 2
        SuggestionKind.AYAH_REF -> 3
        SuggestionKind.HADITH_REF -> 4
        SuggestionKind.FAMOUS_VERSE -> 5
        SuggestionKind.TOPIC -> 6
        SuggestionKind.DID_YOU_MEAN -> 7
    }

    private val NON_SURAH_KEYWORDS = setOf(
        "page", "pg", "p", "safha", "safah", "صفحة", "صفحہ",
        "juz", "juzz", "juz'", "juze", "para", "parah", "sipara", "siparah", "sp", "part", "پارہ", "پاره", "جزء",
        "ruku", "rukoo", "rukuh", "manzil", "hizb", "rub",
        "surah", "sura", "surat", "chapter", "ch", "سورہ", "سورۃ", "سورة",
        "ayah", "ayat", "aya", "aayat", "verse", "آیت", "آية",
        "hadith", "hadees", "hadis", "h"
    )

    private val HADITH_BOOK_TITLES = mapOf(
        "bukhari" to "Sahih al-Bukhari",
        "muslim" to "Sahih Muslim",
        "abudawud" to "Sunan Abu Dawud",
        "tirmidhi" to "Jami' at-Tirmidhi",
        "nasai" to "Sunan an-Nasa'i",
        "ibnmajah" to "Sunan Ibn Majah",
        "nawawi" to "40 Hadith an-Nawawi",
        "malik" to "Muwatta Malik"
    )

    private val HADITH_BOOK_ALIASES: List<Pair<String, String>> = listOf(
        "sahih al bukhari" to "bukhari",
        "sahih bukhari" to "bukhari",
        "al bukhari" to "bukhari",
        "bukhari" to "bukhari",
        "صحيح البخاري" to "bukhari",
        "البخاري" to "bukhari",
        "بخاري" to "bukhari",
        "sahih muslim" to "muslim",
        "imam muslim" to "muslim",
        "muslim" to "muslim",
        "صحيح مسلم" to "muslim",
        "مسلم" to "muslim",
        "sunan abu dawud" to "abudawud",
        "sunan abi dawud" to "abudawud",
        "abu dawud" to "abudawud",
        "abu dawood" to "abudawud",
        "abudawud" to "abudawud",
        "dawud" to "abudawud",
        "dawood" to "abudawud",
        "سنن أبي داود" to "abudawud",
        "أبو داود" to "abudawud",
        "ابو داود" to "abudawud",
        "jami at tirmidhi" to "tirmidhi",
        "jami tirmidhi" to "tirmidhi",
        "at tirmidhi" to "tirmidhi",
        "al tirmidhi" to "tirmidhi",
        "tirmidhi" to "tirmidhi",
        "tirmizi" to "tirmidhi",
        "جامع الترمذي" to "tirmidhi",
        "الترمذي" to "tirmidhi",
        "ترمذي" to "tirmidhi",
        "sunan an nasai" to "nasai",
        "sunan nasai" to "nasai",
        "an nasai" to "nasai",
        "nasai" to "nasai",
        "nisai" to "nasai",
        "سنن النسائي" to "nasai",
        "النسائي" to "nasai",
        "نسائي" to "nasai",
        "sunan ibn majah" to "ibnmajah",
        "ibn majah" to "ibnmajah",
        "ibnmajah" to "ibnmajah",
        "ibn maja" to "ibnmajah",
        "majah" to "ibnmajah",
        "سنن ابن ماجه" to "ibnmajah",
        "ابن ماجه" to "ibnmajah",
        "ابن ماجة" to "ibnmajah",
        "40 hadith an nawawi" to "nawawi",
        "40 hadith nawawi" to "nawawi",
        "40 hadith" to "nawawi",
        "forty hadith" to "nawawi",
        "an nawawi" to "nawawi",
        "nawawi" to "nawawi",
        "arbain" to "nawawi",
        "arbaeen" to "nawawi",
        "الأربعون النووية" to "nawawi",
        "النووية" to "nawawi",
        "نووي" to "nawawi",
        "muwatta malik" to "malik",
        "imam malik" to "malik",
        "muwatta" to "malik",
        "malik" to "malik",
        "موطأ مالك" to "malik",
        "موطأ" to "malik",
        "مالك" to "malik"
    )

    private val HADITH_BOOK_ALIASES_SORTED: List<Pair<String, String>> =
        HADITH_BOOK_ALIASES.sortedByDescending { it.first.length }

    private val STOP_WORDS = setOf(
        "the", "and", "for", "with", "from", "that", "this", "who", "what", "when", "where",
        "how", "about", "verses", "verse", "ayat", "ayah", "surah", "sura", "quran", "qur",
        "in", "of", "to", "on", "is", "are", "was", "be", "me", "my", "our", "allah"
    )
}
