package com.example.data.hadith

/**
 * Catalog of the canonical Hadith collections plus authentic pre-bundled
 * Arabic + English starter hadiths so all 8 books work offline immediately
 * and power the automatic 12-hour Daily Reflection widget even with zero network.
 */
object BundledHadithSeed {

    val books: List<HadithBook> = listOf(
        HadithBook(
            id = "bukhari",
            titleEnglish = "Sahih al-Bukhari",
            titleArabic = "صحيح البخاري",
            compilerEnglish = "Imam Muhammad ibn Ismail al-Bukhari",
            totalCount = 7563,
            cdnSlug = "bukhari",
            approxSizeLabel = "~6.8 MB"
        ),
        HadithBook(
            id = "muslim",
            titleEnglish = "Sahih Muslim",
            titleArabic = "صحيح مسلم",
            compilerEnglish = "Imam Muslim ibn al-Hajjaj",
            totalCount = 7563,
            cdnSlug = "muslim",
            approxSizeLabel = "~6.2 MB"
        ),
        HadithBook(
            id = "abudawud",
            titleEnglish = "Sunan Abu Dawud",
            titleArabic = "سنن أبي داود",
            compilerEnglish = "Imam Abu Dawud al-Sijistani",
            totalCount = 5274,
            cdnSlug = "abudawud",
            approxSizeLabel = "~4.8 MB"
        ),
        HadithBook(
            id = "tirmidhi",
            titleEnglish = "Jami' at-Tirmidhi",
            titleArabic = "جامع الترمذي",
            compilerEnglish = "Imam Muhammad ibn Isa at-Tirmidhi",
            totalCount = 3956,
            cdnSlug = "tirmidhi",
            approxSizeLabel = "~4.4 MB"
        ),
        HadithBook(
            id = "nasai",
            titleEnglish = "Sunan an-Nasa'i",
            titleArabic = "سنن النسائي",
            compilerEnglish = "Imam Ahmad ibn Shu'ayb an-Nasa'i",
            totalCount = 5758,
            cdnSlug = "nasai",
            approxSizeLabel = "~4.6 MB"
        ),
        HadithBook(
            id = "ibnmajah",
            titleEnglish = "Sunan Ibn Majah",
            titleArabic = "سنن ابن ماجه",
            compilerEnglish = "Imam Muhammad ibn Yazid Ibn Majah",
            totalCount = 4341,
            cdnSlug = "ibnmajah",
            approxSizeLabel = "~3.9 MB"
        ),
        HadithBook(
            id = "nawawi",
            titleEnglish = "40 Hadith an-Nawawi",
            titleArabic = "الأربعون النووية",
            compilerEnglish = "Imam Yahya ibn Sharaf an-Nawawi",
            totalCount = 42,
            cdnSlug = "nawawi",
            approxSizeLabel = "~90 KB"
        ),
        HadithBook(
            id = "malik",
            titleEnglish = "Muwatta Malik",
            titleArabic = "موطأ مالك",
            compilerEnglish = "Imam Malik ibn Anas",
            totalCount = 1858,
            cdnSlug = "malik",
            approxSizeLabel = "~2.1 MB"
        )
    )

    val starterHadiths: List<HadithEntry> = listOf(
        HadithEntry(
            bookId = "bukhari",
            hadithNumber = 1,
            chapterNumber = 1,
            chapterTitle = "Revelation (Kitab al-Wahy)",
            arabicText = "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى، فَمَنْ كَانَتْ هِجْرَتُهُ إِلَى اللَّهِ وَرَسُولِهِ فَهِجْرَتُهُ إِلَى اللَّهِ وَرَسُولِهِ، وَمَنْ كَانَتْ هِجْرَتُهُ لِدُنْيَا يُصِيبُهَا أَوْ امْرَأَةٍ يَنْكِحُهَا فَهِجْرَتُهُ إِلَى مَا هَاجَرَ إِلَيْهِ",
            englishText = "The reward of deeds depends upon the intentions and every person will get the reward according to what he has intended. So whoever emigrated for worldly benefits or for a woman to marry, his emigration was for what he emigrated for.",
            narrator = "Umar ibn al-Khattab (RA)",
            grade = "Sahih"
        ),
        HadithEntry(
            bookId = "bukhari",
            hadithNumber = 5027,
            chapterNumber = 66,
            chapterTitle = "Virtues of the Qur'an",
            arabicText = "خَيْرُكُمْ مَنْ تَعَلَّمَ الْقُرْآنَ وَعَلَّمَهُ",
            englishText = "The best among you (Muslims) are those who learn the Qur'an and teach it.",
            narrator = "Uthman ibn Affan (RA)",
            grade = "Sahih"
        ),
        HadithEntry(
            bookId = "bukhari",
            hadithNumber = 6011,
            chapterNumber = 78,
            chapterTitle = "Good Manners and Form (Al-Adab)",
            arabicText = "مَثَلُ الْمُؤْمِنِينَ فِي تَوَادِّهِمْ وَتَرَاحُمِهِمْ وَتَعَاطُفِهِمْ مَثَلُ الْجَسَدِ، إِذَا اشْتَكَى مِنْهُ عُضْوٌ تَدَاعَى لَهُ سَائِرُ الْجَسَدِ بِالسَّهَرِ وَالْحُمَّى",
            englishText = "The parable of the believers in their affection, mercy, and compassion for each other is that of a body. When any limb aches, the whole body reacts with sleeplessness and fever.",
            narrator = "An-Nu'man ibn Bashir (RA)",
            grade = "Sahih"
        ),
        HadithEntry(
            bookId = "bukhari",
            hadithNumber = 6464,
            chapterNumber = 81,
            chapterTitle = "To Make the Heart Tender (Ar-Riqaq)",
            arabicText = "أَحَبُّ الأَعْمَالِ إِلَى اللَّهِ أَدْوَمُهَا وَإِنْ قَلَّ",
            englishText = "The deeds most beloved to Allah are those done regularly even if they are small.",
            narrator = "Aisha (RA)",
            grade = "Sahih"
        ),
        HadithEntry(
            bookId = "bukhari",
            hadithNumber = 6116,
            chapterNumber = 78,
            chapterTitle = "Good Manners and Form (Al-Adab)",
            arabicText = "لَيْسَ الشَّدِيدُ بِالصُّرَعَةِ، إِنَّمَا الشَّدِيدُ الَّذِي يَمْلِكُ نَفْسَهُ عِنْدَ الْغَضَبِ",
            englishText = "The strong is not the one who overcomes the people by his strength, but the strong is the one who controls himself while in anger.",
            narrator = "Abu Hurayrah (RA)",
            grade = "Sahih"
        ),
        HadithEntry(
            bookId = "muslim",
            hadithNumber = 55,
            chapterNumber = 1,
            chapterTitle = "The Book of Faith (Kitab al-Iman)",
            arabicText = "الدِّينُ النَّصِيحَةُ. قُلْنَا: لِمَنْ؟ قَالَ: لِلَّهِ وَلِكِتَابِهِ وَلِرَسُولِهِ وَلأَئِمَّةِ الْمُسْلِمِينَ وَعَامَّتِهِمْ",
            englishText = "Religion is sincerity and well-wishing. We asked: To whom? The Prophet said: To Allah, His Book, His Messenger, and to the leaders of the Muslims and their common folk.",
            narrator = "Tamim ad-Dari (RA)",
            grade = "Sahih"
        ),
        HadithEntry(
            bookId = "muslim",
            hadithNumber = 2564,
            chapterNumber = 45,
            chapterTitle = "Virtue, Enjoining Good Manners & Joining Ties",
            arabicText = "إِنَّ اللَّهَ لَا يَنْظُرُ إِلَى صُوَرِكُمْ وَأَمْوَالِكُمْ، وَلَكِنْ يَنْظُرُ إِلَى قُلُوبِكُمْ وَأَعْمَالِكُمْ",
            englishText = "Verily, Allah does not look at your appearance or your wealth, but rather He looks at your hearts and your deeds.",
            narrator = "Abu Hurayrah (RA)",
            grade = "Sahih"
        ),
        HadithEntry(
            bookId = "muslim",
            hadithNumber = 2699,
            chapterNumber = 48,
            chapterTitle = "Remembrance of Allah, Supplication & Repentance",
            arabicText = "مَنْ نَفَّسَ عَنْ مُؤْمِنٍ كُرْبَةً مِنْ كُرَبِ الدُّنْيَا نَفَّسَ اللَّهُ عَنْهُ كُرْبَةً مِنْ كُرَبِ يَوْمِ الْقِيَامَةِ، وَمَنْ سَلَكَ طَرِيقًا يَلْتَمِسُ فِيهِ عِلْمًا سَهَّلَ اللَّهُ لَهُ بِهِ طَرِيقًا إِلَى الْجَنَّةِ",
            englishText = "Whoever relieves a believer's distress of the distressful aspects of this world, Allah will rescue him from a difficulty of the Day of Resurrection. And whoever treads a path in search of knowledge, Allah will make easy for him a path to Paradise.",
            narrator = "Abu Hurayrah (RA)",
            grade = "Sahih"
        ),
        HadithEntry(
            bookId = "muslim",
            hadithNumber = 2999,
            chapterNumber = 53,
            chapterTitle = "Asceticism and Softening of Hearts",
            arabicText = "عَجَبًا لأَمْرِ الْمُؤْمِنِ إِنَّ أَمْرَهُ كُلَّهُ خَيْرٌ، وَلَيْسَ ذَاكَ لأَحَدٍ إِلَّا لِلْمُؤْمِنِ: إِنْ أَصَابَتْهُ سَرَّاءُ شَكَرَ فَكَانَ خَيْرًا لَهُ، وَإِنْ أَصَابَتْهُ ضَرَّاءُ صَبَرَ فَكَانَ خَيْرًا لَهُ",
            englishText = "Wondrous is the affair of the believer, for there is good for him in every matter, and this is not the case with anyone except the believer: if prosperity attends him, he is thankful and that is good for him; and if adversity befalls him, he endures it patiently and that is better for him.",
            narrator = "Suhayb ar-Rumi (RA)",
            grade = "Sahih"
        ),
        HadithEntry(
            bookId = "abudawud",
            hadithNumber = 4941,
            chapterNumber = 43,
            chapterTitle = "General Behavior (Kitab al-Adab)",
            arabicText = "الرَّاحِمُونَ يَرْحَمُهُمُ الرَّحْمَنُ، ارْحَمُوا مَنْ فِي الأَرْضِ يَرْحَمْكُمْ مَنْ فِي السَّمَاءِ",
            englishText = "The merciful are shown mercy by the Most Merciful. Show mercy to those on the earth, and the One in the heavens will have mercy upon you.",
            narrator = "Abdullah ibn Amr (RA)",
            grade = "Sahih"
        ),
        HadithEntry(
            bookId = "abudawud",
            hadithNumber = 1480,
            chapterNumber = 8,
            chapterTitle = "Prayer — Detailed Injunctions About Witr",
            arabicText = "مَنْ قَرَأَ بِعَشْرِ آيَاتٍ فِي لَيْلَةٍ لَمْ يُكْتَبْ مِنَ الْغَافِلِينَ",
            englishText = "Whoever recites ten verses in a night will not be recorded among the heedless.",
            narrator = "Tamim ad-Dari (RA)",
            grade = "Sahih"
        ),
        HadithEntry(
            bookId = "tirmidhi",
            hadithNumber = 1987,
            chapterNumber = 27,
            chapterTitle = "Righteousness and Maintaining Ties",
            arabicText = "اتَّقِ اللَّهَ حَيْثُمَا كُنْتَ، وَأَتْبِعِ السَّيِّئَةَ الْحَسَنَةَ تَمْحُهَا، وَخَالِقِ النَّاسَ بِخُلُقٍ حَسَنٍ",
            englishText = "Have taqwa (fear and consciousness) of Allah wherever you may be, follow a bad deed with a good deed to wipe it out, and treat people with good character.",
            narrator = "Abu Dharr (RA)",
            grade = "Hasan Sahih"
        ),
        HadithEntry(
            bookId = "tirmidhi",
            hadithNumber = 2317,
            chapterNumber = 36,
            chapterTitle = "Asceticism (Kitab az-Zuhd)",
            arabicText = "مِنْ حُسْنِ إِسْلَامِ الْمَرْءِ تَرْكُهُ مَا لَا يَعْنِيهِ",
            englishText = "Part of the excellence of a person's Islam is leaving alone that which does not concern him.",
            narrator = "Abu Hurayrah (RA)",
            grade = "Sahih"
        ),
        HadithEntry(
            bookId = "nasai",
            hadithNumber = 4995,
            chapterNumber = 47,
            chapterTitle = "Faith and Its Signs",
            arabicText = "الْمُسْلِمُ مَنْ سَلِمَ الْمُسْلِمُونَ مِنْ لِسَانِهِ وَيَدِهِ، وَالْمُؤْمِنُ مَنْ أَمِنَهُ النَّاسُ عَلَى دِمَائِهِمْ وَأَمْوَالِهِمْ",
            englishText = "The Muslim is the one from whose tongue and hand the Muslims are safe, and the believer is the one whom the people trust with their lives and their wealth.",
            narrator = "Abu Hurayrah (RA)",
            grade = "Sahih"
        ),
        HadithEntry(
            bookId = "ibnmajah",
            hadithNumber = 224,
            chapterNumber = 1,
            chapterTitle = "The Book of the Sunnah",
            arabicText = "طَلَبُ الْعِلْمِ فَرِيضَةٌ عَلَى كُلِّ مُسْلِمٍ",
            englishText = "Seeking knowledge is an obligation upon every Muslim.",
            narrator = "Anas ibn Malik (RA)",
            grade = "Sahih"
        ),
        HadithEntry(
            bookId = "ibnmajah",
            hadithNumber = 4250,
            chapterNumber = 37,
            chapterTitle = "Asceticism (Zuhd)",
            arabicText = "التَّائِبُ مِنَ الذَّنْبِ كَمَنْ لَا ذَنْبَ لَهُ",
            englishText = "The one who repents from sin is like one who has not sinned at all.",
            narrator = "Abdullah ibn Mas'ud (RA)",
            grade = "Hasan"
        ),
        HadithEntry(
            bookId = "nawawi",
            hadithNumber = 13,
            chapterNumber = 1,
            chapterTitle = "Al-Arba'in an-Nawawiyya",
            arabicText = "لَا يُؤْمِنُ أَحَدُكُمْ حَتَّى يُحِبَّ لِأَخِيهِ مَا يُحِبُّ لِنَفْسِهِ",
            englishText = "None of you truly believes until he loves for his brother what he loves for himself.",
            narrator = "Anas ibn Malik (RA)",
            grade = "Sahih"
        ),
        HadithEntry(
            bookId = "nawawi",
            hadithNumber = 18,
            chapterNumber = 1,
            chapterTitle = "Al-Arba'in an-Nawawiyya",
            arabicText = "كُنْ فِي الدُّنْيَا كَأَنَّكَ غَرِيبٌ أَوْ عَابِرُ سَبِيلٍ",
            englishText = "Be in this world as though you were a stranger or a traveler passing through.",
            narrator = "Abdullah ibn Umar (RA)",
            grade = "Sahih"
        ),
        HadithEntry(
            bookId = "nawawi",
            hadithNumber = 25,
            chapterNumber = 1,
            chapterTitle = "Al-Arba'in an-Nawawiyya",
            arabicText = "تَبَسُّمُكَ فِي وَجْهِ أَخِيكَ لَكَ صَدَقَةٌ",
            englishText = "Smiling in the face of your brother is an act of charity for you.",
            narrator = "Abu Dharr (RA)",
            grade = "Sahih"
        ),
        HadithEntry(
            bookId = "malik",
            hadithNumber = 1677,
            chapterNumber = 47,
            chapterTitle = "Good Character (Husn al-Khuluq)",
            arabicText = "إِنَّ لِكُلِّ دِينٍ خُلُقًا، وَخُلُقُ الإِسْلَامِ الْحَيَاءُ",
            englishText = "Every religion has an innate moral quality, and the innate moral quality of Islam is modesty.",
            narrator = "Zayd ibn Talhah (RA)",
            grade = "Sahih"
        )
    )
}
