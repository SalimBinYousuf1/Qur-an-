package com.example.feature.hub

data class DailyDua(
    val id: String,
    val category: String,
    val title: String,
    val arabic: String,
    val transliteration: String,
    val english: String,
    val urdu: String,
    val reference: String,
    val recommendedCount: Int = 1
)

object DailyDuasData {
    val categories = listOf(
        "All",
        "Morning",
        "Evening",
        "Sleep",
        "Prayer & Masjid",
        "Ruqyah & Healing",
        "Anxiety & Relief",
        "Forgiveness",
        "Rabbana Duas",
        "Parents & Family",
        "Knowledge & Rizq",
        "Travel & Home",
        "Meals",
        "Rain & Gratitude",
        "Protection & Evil Eye",
        "Istikhara & Decisions",
        "Character & Heart"
    )

    val duas: List<DailyDua> = listOf(
        // 1–6: Morning (6)
        DailyDua(
            id = "morning_gratitude",
            category = "Morning",
            title = "Upon Waking Up",
            arabic = "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ",
            transliteration = "Alhamdulillahil-ladhi ahyana ba'da ma amatana wa ilayhin-nushur",
            english = "All praise is for Allah who gave us life after having taken it from us and unto Him is the resurrection.",
            urdu = "تمام تعریفیں اس اللہ کے لیے ہیں جس نے ہمیں موت (نیند) کے بعد زندگی عطا کی اور اسی کی طرف لوٹ کر جانا ہے۔",
            reference = "Sahih al-Bukhari 6312"
        ),
        DailyDua(
            id = "morning_protection",
            category = "Morning",
            title = "Complete Morning Protection",
            arabic = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
            transliteration = "Bismillahil-ladhi la yadurru ma'asmihi shay'un fil-ardi wa la fis-sama'i wa huwas-Sami'ul-'Alim",
            english = "In the name of Allah, with whose name nothing on earth or in heaven can cause harm, and He is the All-Hearing, All-Knowing.",
            urdu = "اللہ کے نام کے ساتھ جس کے نام کی برکت سے زمین اور آسمان میں کوئی چیز نقصان نہیں پہنچا سکتی اور وہ خوب سننے والا، جاننے والا ہے۔",
            reference = "Sunan Abi Dawud 5088",
            recommendedCount = 3
        ),
        DailyDua(
            id = "morning_asbahna",
            category = "Morning",
            title = "Entering the Morning Upon Islam",
            arabic = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
            transliteration = "Asbahna wa asbahal-mulku lillah, walhamdulillah, la ilaha illallahu wahdahu la sharika lah, lahul-mulku wa lahul-hamdu wa Huwa 'ala kulli shay'in Qadir",
            english = "We have reached the morning and with it all dominion belongs to Allah; all praise is for Allah. None has the right to be worshipped except Allah alone without partner; to Him belongs all sovereignty and praise, and He has power over all things.",
            urdu = "ہم نے اور اللہ کی پوری بادشاہت نے صبح کی، تمام تعریفیں اللہ کے لیے ہیں، اس کے سوا کوئی معبود نہیں، وہ اکیلا ہے اور ہر چیز پر قادر ہے۔",
            reference = "Sahih Muslim 2723"
        ),
        DailyDua(
            id = "morning_knowledge_rizq",
            category = "Morning",
            title = "Beneficial Knowledge & Halal Provision",
            arabic = "اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْمًا نَافِعًا، وَرِزْقًا طَيِّبًا، وَعَمَلًا مُتَقَبَّلًا",
            transliteration = "Allahumma inni as'aluka 'ilman nafi'a, wa rizqan tayyiba, wa 'amalan mutaqabbala",
            english = "O Allah, I ask You for beneficial knowledge, pure and wholesome provision, and deeds that are accepted.",
            urdu = "اے اللہ! میں تجھ سے نفع بخش علم، پاک رزق اور مقبول عمل کا سوال کرتا ہوں۔",
            reference = "Sunan Ibn Majah 925"
        ),
        DailyDua(
            id = "morning_afiyah",
            category = "Morning",
            title = "Pardon & Wellbeing (Afiyah)",
            arabic = "اللَّهُمَّ عَافِنِي فِي بَدَنِي، اللَّهُمَّ عَافِنِي فِي سَمْعِي، اللَّهُمَّ عَافِنِي فِي بَصَرِي، لَا إِلَٰهَ إِلَّا أَنْتَ",
            transliteration = "Allahumma 'afini fi badani, Allahumma 'afini fi sam'i, Allahumma 'afini fi basari, la ilaha illa Anta",
            english = "O Allah, grant me health in my body; O Allah, grant me health in my hearing; O Allah, grant me health in my sight. None has the right to be worshipped except You.",
            urdu = "اے اللہ! میرے جسم کو عافیت دے، میری سماعت کو عافیت دے، میری بینائی کو عافیت دے، تیرے سوا کوئی معبود نہیں۔",
            reference = "Sunan Abi Dawud 5090",
            recommendedCount = 3
        ),
        DailyDua(
            id = "morning_hasbiyallah",
            category = "Morning",
            title = "Allah Is Sufficient for Me",
            arabic = "حَسْبِيَ اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ",
            transliteration = "Hasbiyallahu la ilaha illa Huwa, 'alayhi tawakkaltu wa Huwa Rabbul-'Arshil-'Azim",
            english = "Allah is sufficient for me; there is no deity except Him. On Him I have relied, and He is the Lord of the Great Throne.",
            urdu = "اللہ میرے لیے کافی ہے، اس کے سوا کوئی معبود نہیں، اسی پر میں نے بھروسہ کیا اور وہ عرشِ عظیم کا رب ہے۔",
            reference = "Surah At-Tawbah 9:129",
            recommendedCount = 7
        ),

        // 7–11: Evening (5)
        DailyDua(
            id = "evening_contentment",
            category = "Evening",
            title = "Contentment with Allah & Islam",
            arabic = "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيًّا",
            transliteration = "Raditu billahi Rabba, wa bil-Islami dina, wa bi-Muhammadin (sallallahu 'alayhi wa sallam) nabiyya",
            english = "I am pleased with Allah as my Lord, Islam as my religion, and Muhammad ﷺ as my Prophet.",
            urdu = "میں اللہ کے رب ہونے پر، اسلام کے دین ہونے پر اور محمد ﷺ کے نبی ہونے پر راضی ہوں۔",
            reference = "Musnad Ahmad 18967",
            recommendedCount = 3
        ),
        DailyDua(
            id = "evening_shelter",
            category = "Evening",
            title = "Refuge in Allah's Perfect Words",
            arabic = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",
            transliteration = "A'udhu bikalimatillahit-tammati min sharri ma khalaq",
            english = "I seek refuge in the perfect words of Allah from the evil of what He has created.",
            urdu = "میں اللہ کے کامل کلمات کی پناہ مانگتا ہوں ہر اس چیز کے شر سے جو اس نے پیدا کی ہے۔",
            reference = "Sahih Muslim 2709",
            recommendedCount = 3
        ),
        DailyDua(
            id = "evening_amsayna",
            category = "Evening",
            title = "Entering the Evening in Gratitude",
            arabic = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ",
            transliteration = "Amsayna wa amsal-mulku lillah, walhamdulillah, la ilaha illallahu wahdahu la sharika lah",
            english = "We have reached the evening and with it all dominion belongs to Allah; all praise is for Allah, none has the right to be worshipped except Allah alone.",
            urdu = "ہم نے اور اللہ کی پوری بادشاہت نے شام کی، تمام تعریفیں اللہ کے لیے ہیں، اس کے سوا کوئی معبود نہیں۔",
            reference = "Sahih Muslim 2723"
        ),
        DailyDua(
            id = "evening_bika_amsayna",
            category = "Evening",
            title = "By You We Live & Return",
            arabic = "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ",
            transliteration = "Allahumma bika amsayna, wa bika asbahna, wa bika nahya, wa bika namutu, wa ilaykal-masir",
            english = "O Allah, by Your leave we have reached the evening and by Your leave we reach the morning; by You we live and by You we die, and unto You is our final return.",
            urdu = "اے اللہ! تیری ہی توفیق سے ہم نے شام کی اور صبح کی، تیرے ہی نام سے جیتے اور مرتے ہیں اور تیری ہی طرف لوٹنا ہے۔",
            reference = "Jami' at-Tirmidhi 3391"
        ),
        DailyDua(
            id = "evening_heart_steadfast",
            category = "Evening",
            title = "Steadfastness of the Heart",
            arabic = "يَا مُقَلِّبَ الْقُلُوبِ ثَبِّتْ قَلْبِي عَلَى دِينِكَ",
            transliteration = "Ya Muqallibal-qulubi thabbit qalbi 'ala dinik",
            english = "O Turner of hearts, keep my heart firm upon Your religion.",
            urdu = "اے دلوں کو پھیرنے والے! میرے دل کو اپنے دین پر ثابت قدم رکھ۔",
            reference = "Jami' at-Tirmidhi 2140",
            recommendedCount = 3
        ),

        // 12–16: Sleep (5)
        DailyDua(
            id = "sleep_bismika",
            category = "Sleep",
            title = "Before Going to Sleep",
            arabic = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا",
            transliteration = "Bismika Allahumma amutu wa ahya",
            english = "In Your name, O Allah, I die (sleep) and I live.",
            urdu = "اے اللہ! تیرے ہی نام کے ساتھ میں مرتا ہوں (سوتا ہوں) اور جیتا ہوں۔",
            reference = "Sahih al-Bukhari 6324"
        ),
        DailyDua(
            id = "sleep_protection",
            category = "Sleep",
            title = "Protection on the Night of Rest",
            arabic = "اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ",
            transliteration = "Allahumma qini 'adhabaka yawma tab'athu 'ibadak",
            english = "O Allah, protect me from Your punishment on the Day You resurrect Your servants.",
            urdu = "اے اللہ! مجھے اپنے عذاب سے بچا لے جس دن تو اپنے بندوں کو اٹھائے گا۔",
            reference = "Sunan Abi Dawud 5045",
            recommendedCount = 3
        ),
        DailyDua(
            id = "sleep_surrender",
            category = "Sleep",
            title = "Entrusting the Soul to Allah",
            arabic = "اللَّهُمَّ أَسْلَمْتُ نَفْسِي إِلَيْكَ، وَفَوَّضْتُ أَمْرِي إِلَيْكَ، وَوَجَّهْتُ وَجْهِي إِلَيْكَ، وَأَلْجَأْتُ ظَهْرِي إِلَيْكَ، رَغْبَةً وَرَهْبَةً إِلَيْكَ",
            transliteration = "Allahumma aslamtu nafsi ilayka, wa fawwadtu amri ilayka, wa wajjahtu wajhi ilayka, wa alja'tu zahri ilayka, raghbatan wa rahbatan ilayka",
            english = "O Allah, I submit myself to You, entrust my affair to You, turn my face toward You, and rely upon You in hope and awe of You.",
            urdu = "اے اللہ! میں نے اپنے آپ کو تیرے سپرد کر دیا، اپنا معاملہ تیرے حوالے کیا اور امید و خوف کے ساتھ تیرا ہی سہارا لیا۔",
            reference = "Sahih al-Bukhari 6311"
        ),
        DailyDua(
            id = "sleep_subhanallah_33",
            category = "Sleep",
            title = "Tasbih Fatimah Before Sleep",
            arabic = "سُبْحَانَ اللَّهِ (٣٣) ۞ الْحَمْدُ لِلَّهِ (٣٣) ۞ اللَّهُ أَكْبَرُ (٣٤)",
            transliteration = "SubhanAllah (33x), Alhamdulillah (33x), Allahu Akbar (34x)",
            english = "Glory be to Allah (33x), All praise is for Allah (33x), Allah is the Greatest (34x).",
            urdu = "سبحان اللہ (۳۳ مرتبہ)، الحمد للہ (۳۳ مرتبہ)، اللہ اکبر (۳۴ مرتبہ)۔",
            reference = "Sahih al-Bukhari 6318"
        ),
        DailyDua(
            id = "sleep_waking_night",
            category = "Sleep",
            title = "Upon Waking Restlessly at Night",
            arabic = "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، سُبْحَانَ اللَّهِ وَالْحَمْدُ لِلَّهِ وَلَا إِلَٰهَ إِلَّا اللَّهُ وَاللَّهُ أَكْبَرُ",
            transliteration = "La ilaha illallahu wahdahu la sharika lah, lahul-mulku wa lahul-hamdu wa Huwa 'ala kulli shay'in Qadir. SubhanAllah walhamdulillah wa la ilaha illallah wallahu Akbar",
            english = "There is no deity except Allah alone, without partner; to Him belongs all sovereignty and praise and He is over all things capable. Glory be to Allah, all praise is for Allah, none is worthy of worship except Allah, and Allah is the Greatest.",
            urdu = "اللہ کے سوا کوئی معبود نہیں وہ اکیلا ہے، اسی کی بادشاہت اور حمد ہے۔ اللہ پاک ہے، تمام تعریف اللہ کے لیے ہے اور اللہ سب سے بڑا ہے۔",
            reference = "Sahih al-Bukhari 1154"
        ),

        // 17–22: Prayer & Masjid (6)
        DailyDua(
            id = "masjid_enter",
            category = "Prayer & Masjid",
            title = "Entering the Masjid",
            arabic = "اللَّهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ",
            transliteration = "Allahummaftah li abwaba rahmatik",
            english = "O Allah, open for me the doors of Your mercy.",
            urdu = "اے اللہ! میرے لیے اپنی رحمت کے دروازے کھول دے۔",
            reference = "Sahih Muslim 713"
        ),
        DailyDua(
            id = "masjid_exit",
            category = "Prayer & Masjid",
            title = "Leaving the Masjid",
            arabic = "اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ فَضْلِكَ",
            transliteration = "Allahumma inni as'aluka min fadlik",
            english = "O Allah, I ask You from Your boundless bounty.",
            urdu = "اے اللہ! میں تجھ سے تیرے فضل کا سوال کرتا ہوں۔",
            reference = "Sahih Muslim 713"
        ),
        DailyDua(
            id = "wudu_after",
            category = "Prayer & Masjid",
            title = "After Completing Wudu",
            arabic = "أَشْهَدُ أَنْ لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ وَأَشْهَدُ أَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ، اللَّهُمَّ اجْعَلْنِي مِنَ التَّوَّابِينَ وَاجْعَلْنِي مِنَ الْمُتَطَهِّرِينَ",
            transliteration = "Ash-hadu an la ilaha illallahu wahdahu la sharika lahu wa ash-hadu anna Muhammadan 'abduhu wa Rasuluh. Allahummaj-'alni minat-tawwabina waj-'alni minal-mutatahhirin",
            english = "I bear witness that none has the right to be worshipped except Allah alone without partner, and Muhammad ﷺ is His servant and Messenger. O Allah, make me among those who constantly repent and those who purify themselves.",
            urdu = "میں گواہی دیتا ہوں کہ اللہ کے سوا کوئی معبود نہیں اور محمد ﷺ اس کے بندے اور رسول ہیں۔ اے اللہ! مجھے توبہ کرنے والوں اور پاک رہنے والوں میں شامل فرما۔",
            reference = "Jami' at-Tirmidhi 55"
        ),
        DailyDua(
            id = "after_adhan",
            category = "Prayer & Masjid",
            title = "After Hearing the Adhan",
            arabic = "اللَّهُمَّ رَبَّ هَٰذِهِ الدَّعْوَةِ التَّامَّةِ، وَالصَّلَاةِ الْقَائِمَةِ، آتِ مُحَمَّدًا الْوَسِيلَةَ وَالْفَضِيلَةَ، وَابْعَثْهُ مَقَامًا مَحْمُودًا الَّذِي وَعَدْتَهُ",
            transliteration = "Allahumma Rabba hadhihid-da'watit-tammah, was-salatil-qa'imah, ati Muhammadanil-wasilata wal-fadilah, wab'ath-hu maqaman mahmudanil-ladhi wa'adtah",
            english = "O Allah, Lord of this perfect call and established prayer, grant Muhammad ﷺ the intercession and favor, and raise him to the praised station You have promised him.",
            urdu = "اے اللہ! اس کامل پکار اور قائم ہونے والی نماز کے رب! محمد ﷺ کو وسیلہ اور فضیلت عطا فرما اور انہیں مقامِ محمود پر فائز فرما۔",
            reference = "Sahih al-Bukhari 614"
        ),
        DailyDua(
            id = "between_sujud",
            category = "Prayer & Masjid",
            title = "Sitting Between the Two Prostrations",
            arabic = "رَبِّ اغْفِرْ لِي، رَبِّ اغْفِرْ لِي",
            transliteration = "Rabbigh-fir li, Rabbigh-fir li",
            english = "My Lord, forgive me; my Lord, forgive me.",
            urdu = "اے میرے رب! مجھے معاف فرما، اے میرے رب! مجھے معاف فرما۔",
            reference = "Sunan Abi Dawud 874",
            recommendedCount = 2
        ),
        DailyDua(
            id = "prayer_qunoot_witr",
            category = "Prayer & Masjid",
            title = "Dua Qunoot (Witr Guidance)",
            arabic = "اللَّهُمَّ اهْدِنِي فِيمَنْ هَدَيْتَ، وَعَافِنِي فِيمَنْ عَافَيْتَ، وَتَوَلَّنِي فِيمَنْ تَوَلَّيْتَ، وَبَارِكْ لِي فِيمَا أَعْطَيْتَ، وَقِنِي شَرَّ مَا قَضَيْتَ",
            transliteration = "Allahummah-dini fiman hadayt, wa 'afini fiman 'afayt, wa tawallani fiman tawallayt, wa barik li fima a'tayt, wa qini sharra ma qadayt",
            english = "O Allah, guide me among those You have guided, grant me wellbeing among those You have spared, take me into Your care among those You have protected, bless what You have given me, and shield me from the evil of what You have decreed.",
            urdu = "اے اللہ! مجھے ان لوگوں میں ہدایت دے جنہیں تو نے ہدایت دی، مجھے عافیت دے، اپنی ولایت میں رکھ، اپنی عطا میں برکت دے اور ہر شر سے بچا۔",
            reference = "Sunan Abi Dawud 1425"
        ),

        // 23–27: Ruqyah & Healing (5)
        DailyDua(
            id = "ruqyah_shifa",
            category = "Ruqyah & Healing",
            title = "Ruqyah for Complete Healing",
            arabic = "اللَّهُمَّ رَبَّ النَّاسِ أَذْهِبِ الْبَاسَ، اشْفِهِ وَأَنْتَ الشَّافِي، لَا شِفَاءَ إِلَّا شِفَاؤُكَ، شِفَاءً لَا يُغَادِرُ سَقَمًا",
            transliteration = "Allahumma Rabban-nas, adhhibil-ba'sa, ishfi wa Antash-Shafi, la shifa'a illa shifa'uka, shifa'an la yughadiru saqama",
            english = "O Allah, Lord of mankind, remove the illness. Cure, for You are the Healer. There is no cure except Your cure, a cure that leaves behind no ailment.",
            urdu = "اے اللہ! لوگوں کے رب، تکلیف دور فرما، شفا عطا کر تو ہی شفا دینے والا ہے، ایسی شفا جو کسی بیماری کو باقی نہ چھوڑے۔",
            reference = "Sahih al-Bukhari 5743"
        ),
        DailyDua(
            id = "ruqyah_pain",
            category = "Ruqyah & Healing",
            title = "Hand Over Pain (Ruqyah)",
            arabic = "أَعُوذُ بِاللَّهِ وَقُدْرَتِهِ مِنْ شَرِّ مَا أَجِدُ وَأُحَاذِرُ",
            transliteration = "A'udhu billahi wa qudratihi min sharri ma ajidu wa uhadhir",
            english = "I seek refuge in Allah and His power from the evil of what I feel and guard against.",
            urdu = "میں اللہ اور اس کی قدرت کی پناہ مانگتا ہوں اس شر سے جو میں محسوس کرتا ہوں اور جس سے ڈرتا ہوں۔",
            reference = "Sahih Muslim 2202",
            recommendedCount = 7
        ),
        DailyDua(
            id = "ruqyah_sick_visit",
            category = "Ruqyah & Healing",
            title = "Visiting Someone Who Is Unwell",
            arabic = "أَسْأَلُ اللَّهَ الْعَظِيمَ رَبَّ الْعَرْشِ الْعَظِيمِ أَنْ يَشْفِيَكَ",
            transliteration = "As'alullahal-'Azima Rabbal-'Arshil-'Azimi an yashfiyak",
            english = "I ask Allah the Mighty, Lord of the Mighty Throne, to heal you completely.",
            urdu = "میں عظمت والے اللہ، عرشِ عظیم کے رب سے دعا کرتا ہوں کہ وہ تمہیں شفا عطا فرمائے۔",
            reference = "Jami' at-Tirmidhi 2083",
            recommendedCount = 7
        ),
        DailyDua(
            id = "ruqyah_ayyub",
            category = "Ruqyah & Healing",
            title = "Dua of Prophet Ayyub (AS) for Cure",
            arabic = "أَنِّي مَسَّنِيَ الضُّرُّ وَأَنْتَ أَرْحَمُ الرَّاحِمِينَ",
            transliteration = "Anni massaniyad-durru wa Anta Arhamur-Rahimin",
            english = "Indeed, adversity has touched me, and You are the Most Merciful of the merciful.",
            urdu = "بے شک مجھے تکلیف پہنچی ہے اور تو سب رحم کرنے والوں سے بڑھ کر رحم کرنے والا ہے۔",
            reference = "Surah Al-Anbiya 21:83"
        ),
        DailyDua(
            id = "ruqyah_jibril",
            category = "Ruqyah & Healing",
            title = "Ruqyah Taught by Jibril (AS)",
            arabic = "بِسْمِ اللَّهِ أَرْقِيكَ، مِنْ كُلِّ شَيْءٍ يُؤْذِيكَ، مِنْ شَرِّ كُلِّ نَفْسٍ أَوْ عَيْنِ حَاسِدٍ، اللَّهُ يَشْفِيكَ",
            transliteration = "Bismillahi arqika, min kulli shay'in yu'dhika, min sharri kulli nafsin aw 'ayni hasidin, Allahu yashfika",
            english = "In the name of Allah I perform ruqyah for you from everything that harms you, from the evil of every soul or envious eye; may Allah heal you.",
            urdu = "اللہ کے نام سے میں دم کرتا ہوں ہر اس چیز سے جو تجھے تکلیف دے، ہر نفس اور حاسد کی نظر کے شر سے، اللہ تجھے شفا دے۔",
            reference = "Sahih Muslim 2186"
        ),

        // 28–32: Anxiety & Relief (5)
        DailyDua(
            id = "anxiety_relief",
            category = "Anxiety & Relief",
            title = "Ease from Distress & Worry",
            arabic = "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ، وَالْعَجْزِ وَالْكَسَلِ، وَالْبُخْلِ وَالْجُبْنِ، وَضَلَعِ الدَّيْنِ وَغَلَبَةِ الرِّجَالِ",
            transliteration = "Allahumma inni a'udhu bika minal-hammi wal-hazan, wal-'ajzi wal-kasal, wal-bukhli wal-jubn, wa dala'id-dayni wa ghalabatir-rijal",
            english = "O Allah, I seek refuge in You from anxiety and sorrow, weakness and laziness, miserliness and cowardice, the burden of debt, and being overpowered by people.",
            urdu = "اے اللہ! میں تیری پناہ مانگتا ہوں فکر و غم، عاجزی اور سستی، بخل اور بزدلی، قرض کے بوجھ اور لوگوں کے غلبے سے۔",
            reference = "Sahih al-Bukhari 6369"
        ),
        DailyDua(
            id = "anxiety_yunus",
            category = "Anxiety & Relief",
            title = "Dua of Prophet Yunus (AS)",
            arabic = "لَا إِلَٰهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ",
            transliteration = "La ilaha illa Anta Subhanaka inni kuntu minaz-zalimin",
            english = "There is no deity except You; exalted are You. Indeed, I have been of the wrongdoers.",
            urdu = "تیرے سوا کوئی معبود نہیں، تو پاک ہے، بے شک میں ظالموں میں سے ہوں۔",
            reference = "Surah Al-Anbiya 21:87",
            recommendedCount = 3
        ),
        DailyDua(
            id = "anxiety_no_easy",
            category = "Anxiety & Relief",
            title = "Making Hard Matters Easy",
            arabic = "اللَّهُمَّ لَا سَهْلَ إِلَّا مَا جَعَلْتَهُ سَهْلًا، وَأَنْتَ تَجْعَلُ الْحَزْنَ إِذَا شِئْتَ سَهْلًا",
            transliteration = "Allahumma la sahla illa ma ja'altahu sahla, wa Anta taj'alul-hazna idha shi'ta sahla",
            english = "O Allah, nothing is easy except what You make easy, and You make what is difficult easy whenever You will.",
            urdu = "اے اللہ! کوئی کام آسان نہیں مگر جسے تو آسان کر دے اور تو مشکل کام کو جب چاہے آسان کر دیتا ہے۔",
            reference = "Sahih Ibn Hibban 974"
        ),
        DailyDua(
            id = "anxiety_ya_hayyu",
            category = "Anxiety & Relief",
            title = "Calling Upon Al-Hayy Al-Qayyum",
            arabic = "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ، أَصْلِحْ لِي شَأْنِي كُلَّهُ وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ",
            transliteration = "Ya Hayyu ya Qayyumu birahmatika astaghith, aslih li sha'ni kullahu wa la takilni ila nafsi tarfata 'ayn",
            english = "O Ever-Living, O Sustainer of all, in Your mercy I seek relief. Set right all of my affairs and do not leave me to myself even for the blink of an eye.",
            urdu = "اے ہمیشہ زندہ اور سب کو تھامنے والے! میں تیری رحمت کی فریاد کرتا ہوں، میرے تمام معاملات سنوار دے اور پلک جھپکنے بھر بھی مجھے میرے نفس کے حوالے نہ کر۔",
            reference = "Sunan an-Nasa'i 10405"
        ),
        DailyDua(
            id = "anxiety_debt",
            category = "Anxiety & Relief",
            title = "Sufficiency & Relief from Debt",
            arabic = "اللَّهُمَّ اكْفِنِي بِحَلَالِكَ عَنْ حَرَامِكَ، وَأَغْنِنِي بِفَضْلِكَ عَمَّنْ سِوَاكَ",
            transliteration = "Allahummak-fini bihalalika 'an haramik, wa aghnini bifadlika 'amman siwak",
            english = "O Allah, suffice me with what You have made lawful against what You have forbidden, and enrich me by Your grace so I need none beside You.",
            urdu = "اے اللہ! مجھے اپنے حلال کے ذریعے حرام سے بچا لے اور اپنے فضل کے ذریعے اپنے سوا سب سے بے نیاز کر دے۔",
            reference = "Jami' at-Tirmidhi 3563"
        ),

        // 33–36: Forgiveness (4)
        DailyDua(
            id = "sayyidul_istighfar",
            category = "Forgiveness",
            title = "Sayyid al-Istighfar (Master Repentance)",
            arabic = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَٰهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ",
            transliteration = "Allahumma Anta Rabbi la ilaha illa Anta, khalaqtani wa ana 'abduka, wa ana 'ala 'ahdika wa wa'dika mastata'tu, a'udhu bika min sharri ma sana'tu, abu'u laka bini'matika 'alayya wa abu'u bidhanbi faghfir li fa innahu la yaghfirudh-dhunuba illa Anta",
            english = "O Allah, You are my Lord; none has the right to be worshipped except You. You created me and I am Your servant, and I abide to Your covenant and promise as best I can. I acknowledge Your favor and my sin, so forgive me, for none forgives sins except You.",
            urdu = "اے اللہ! تو میرا رب ہے، تیرے سوا کوئی معبود نہیں، تو نے مجھے پیدا کیا اور میں تیرا بندہ ہوں۔ پس مجھے بخش دے کیونکہ تیرے سوا گناہوں کو کوئی معاف نہیں کرتا۔",
            reference = "Sahih al-Bukhari 6306"
        ),
        DailyDua(
            id = "forgiveness_afuww",
            category = "Forgiveness",
            title = "Laylatul Qadr Forgiveness Dua",
            arabic = "اللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي",
            transliteration = "Allahumma innaka 'Afuwwun tuhibbul-'afwa fa'fu 'anni",
            english = "O Allah, indeed You are Pardoning and love to pardon, so pardon me.",
            urdu = "اے اللہ! بے شک تو معاف فرمانے والا ہے اور معافی کو پسند فرماتا ہے، پس مجھے معاف فرما دے۔",
            reference = "Jami' at-Tirmidhi 3513",
            recommendedCount = 3
        ),
        DailyDua(
            id = "forgiveness_abu_bakr",
            category = "Forgiveness",
            title = "Mercy & Forgiveness Taught to Abu Bakr (RA)",
            arabic = "اللَّهُمَّ إِنِّي ظَلَمْتُ نَفْسِي ظُلْمًا كَثِيرًا وَلَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ، فَاغْفِرْ لِي مَغْفِرَةً مِنْ عِنْدِكَ وَارْحَمْنِي إِنَّكَ أَنْتَ الْغَفُورُ الرَّحِيمُ",
            transliteration = "Allahumma inni zalamtu nafsi zulman kathiran wa la yaghfirudh-dhunuba illa Anta, faghfir li maghfiratan min 'indika warhamni innaka Antal-Ghafurur-Rahim",
            english = "O Allah, I have wronged myself greatly and none forgives sins except You. Grant me forgiveness from Yourself and have mercy upon me; surely You are the All-Forgiving, Most Merciful.",
            urdu = "اے اللہ! میں نے اپنے نفس پر بہت ظلم کیا اور تیرے سوا گناہ کوئی معاف نہیں کرتا، پس مجھے بخش دے اور مجھ پر رحم فرما۔",
            reference = "Sahih al-Bukhari 834"
        ),
        DailyDua(
            id = "forgiveness_all",
            category = "Forgiveness",
            title = "Forgiveness for Believers",
            arabic = "رَبَّنَا اغْفِرْ لِي وَلِوَالِدَيَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ الْحِسَابُ",
            transliteration = "Rabbanagh-fir li wa liwalidayya wa lil-mu'minina yawma yaqumul-hisab",
            english = "Our Lord, forgive me and my parents and the believers on the Day the account is established.",
            urdu = "اے ہمارے رب! مجھے، میرے والدین کو اور تمام مومنوں کو حساب کے دن بخش دے۔",
            reference = "Surah Ibrahim 14:41"
        ),

        // 37–43: Rabbana Duas (7)
        DailyDua(
            id = "rabbana_dunya_akhirah",
            category = "Rabbana Duas",
            title = "Good in This World & the Hereafter",
            arabic = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
            transliteration = "Rabbana atina fid-dunya hasanatan wa fil-akhirati hasanatan wa qina 'adhaban-nar",
            english = "Our Lord, grant us good in this world and good in the Hereafter, and protect us from the punishment of the Fire.",
            urdu = "اے ہمارے رب! ہمیں دنیا میں بھی بھلائی عطا فرما اور آخرت میں بھی بھلائی عطا فرما اور ہمیں آگ کے عذاب سے بچا۔",
            reference = "Surah Al-Baqarah 2:201"
        ),
        DailyDua(
            id = "rabbana_no_deviation",
            category = "Rabbana Duas",
            title = "Keep Our Hearts Guided",
            arabic = "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِن لَّدُنكَ رَحْمَةً إِنَّكَ أَنتَ الْوَهَّابُ",
            transliteration = "Rabbana la tuzigh qulubana ba'da idh hadaytana wa hab lana min ladunka rahmah, innaka Antal-Wahhab",
            english = "Our Lord, let not our hearts deviate after You have guided us, and grant us from Yourself mercy. Indeed, You are the Bestower.",
            urdu = "اے ہمارے رب! ہدایت دینے کے بعد ہمارے دلوں کو ٹیڑھا نہ کر اور ہمیں اپنے پاس سے رحمت عطا فرما، بے شک تو بڑا عطا کرنے والا ہے۔",
            reference = "Surah Ali 'Imran 3:8"
        ),
        DailyDua(
            id = "rabbana_sabr",
            category = "Rabbana Duas",
            title = "Patience & Steadfastness",
            arabic = "رَبَّنَا أَفْرِغْ عَلَيْنَا صَبْرًا وَثَبِّتْ أَقْدَامَنَا وَانصُرْنَا عَلَى الْقَوْمِ الْكَافِرِينَ",
            transliteration = "Rabbana afrigh 'alayna sabran wa thabbit aqdamana wansurna 'alal-qawmil-kafirin",
            english = "Our Lord, pour upon us patience, plant firmly our feet, and grant us victory.",
            urdu = "اے ہمارے رب! ہم پر صبر نازل فرما، ہمارے قدم جما دے اور ہمیں فتح عطا فرما۔",
            reference = "Surah Al-Baqarah 2:250"
        ),
        DailyDua(
            id = "rabbana_no_burden",
            category = "Rabbana Duas",
            title = "Not Burdening Us Beyond Strength",
            arabic = "رَبَّنَا لَا تُؤَاخِذْنَا إِن نَّسِينَا أَوْ أَخْطَأْنَا، رَبَّنَا وَلَا تُحَمِّلْنَا مَا لَا طَاقَةَ لَنَا بِهِ، وَاعْفُ عَنَّا وَاغْفِرْ لَنَا وَارْحَمْنَا",
            transliteration = "Rabbana la tu'akhidhna in nasina aw akhta'na, Rabbana wa la tuhammilna ma la taqata lana bih, wa'fu 'anna waghfir lana warhamna",
            english = "Our Lord, do not impose blame upon us if we forget or err. Do not burden us with that which we cannot bear. Pardon us, forgive us, and have mercy upon us.",
            urdu = "اے ہمارے رب! اگر ہم بھول جائیں یا غلطی کر بیٹھیں تو ہماری پکڑ نہ فرما، ہم پر ایسا بوجھ نہ ڈال جو ہم نہ اٹھا سکیں، ہمیں معاف کر دے اور ہم پر رحم فرما۔",
            reference = "Surah Al-Baqarah 2:286"
        ),
        DailyDua(
            id = "rabbana_zalamna",
            category = "Rabbana Duas",
            title = "Dua of Adam & Hawwa (AS)",
            arabic = "رَبَّنَا ظَلَمْنَا أَنفُسَنَا وَإِن لَّمْ تَغْفِرْ لَنَا وَتَرْحَمْنَا لَنَكُونَنَّ مِنَ الْخَاسِرِينَ",
            transliteration = "Rabbana zalamna anfusana wa in lam taghfir lana wa tarhamna lanakunanna minal-khasirin",
            english = "Our Lord, we have wronged ourselves, and if You do not forgive us and have mercy upon us, we will surely be among the losers.",
            urdu = "اے ہمارے رب! ہم نے اپنی جانوں پر ظلم کیا، اگر تو نے ہمیں معاف نہ کیا اور ہم پر رحم نہ فرمایا تو ہم نقصان اٹھانے والوں میں سے ہو جائیں گے۔",
            reference = "Surah Al-A'raf 7:23"
        ),
        DailyDua(
            id = "rabbana_musa_khayr",
            category = "Rabbana Duas",
            title = "Dua of Prophet Musa (AS) for Goodness",
            arabic = "رَبِّ إِنِّي لِمَا أَنزَلْتَ إِلَيَّ مِنْ خَيْرٍ فَقِيرٌ",
            transliteration = "Rabbi inni lima anzalta ilayya min khayrin faqir",
            english = "My Lord, indeed I am in desperate need of whatever good You would send down to me.",
            urdu = "اے میرے رب! تو جو بھی خیر مجھ پر نازل فرمائے میں اس کا محتاج ہوں۔",
            reference = "Surah Al-Qasas 28:24"
        ),
        DailyDua(
            id = "rabbana_accept",
            category = "Rabbana Duas",
            title = "Acceptance of Deeds",
            arabic = "رَبَّنَا تَقَبَّلْ مِنَّا إِنَّكَ أَنتَ السَّمِيعُ الْعَلِيمُ",
            transliteration = "Rabbana taqabbal minna innaka Antas-Sami'ul-'Alim",
            english = "Our Lord, accept this from us. Indeed, You are the All-Hearing, the All-Knowing.",
            urdu = "اے ہمارے رب! ہم سے یہ قبول فرما لے، بے شک تو سب کچھ سننے والا اور جاننے والا ہے۔",
            reference = "Surah Al-Baqarah 2:127"
        ),

        // 44–47: Parents & Family (4)
        DailyDua(
            id = "parents_mercy",
            category = "Parents & Family",
            title = "Mercy for Parents",
            arabic = "رَّبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا",
            transliteration = "Rabbir-hamhuma kama rabbayani saghira",
            english = "My Lord, have mercy upon them both as they brought me up when I was small.",
            urdu = "اے میرے رب! ان دونوں پر رحم فرما جیسا کہ انہوں نے بچپن میں میری پرورش کی۔",
            reference = "Surah Al-Isra 17:24"
        ),
        DailyDua(
            id = "family_coolness",
            category = "Parents & Family",
            title = "Comfort of the Eyes in Family",
            arabic = "رَبَّنَا هَبْ لَنَا مِنْ أَزْوَاجِنَا وَذُرِّيَّاتِنَا قُرَّةَ أَعْيُنٍ وَاجْعَلْنَا لِلْمُتَّقِينَ إِمَامًا",
            transliteration = "Rabbana hab lana min azwajina wa dhurriyyatina qurrata a'yunin waj-'alna lil-muttaqina imama",
            english = "Our Lord, grant us from among our spouses and offspring comfort to our eyes, and make us an example for the righteous.",
            urdu = "اے ہمارے رب! ہمیں ہمارے ازواج اور اولاد سے آنکھوں کی ٹھنڈک عطا فرما اور ہمیں پرہیزگاروں کا امام بنا۔",
            reference = "Surah Al-Furqan 25:74"
        ),
        DailyDua(
            id = "family_salah",
            category = "Parents & Family",
            title = "Establishing Prayer Across Generations",
            arabic = "رَبِّ اجْعَلْنِي مُقِيمَ الصَّلَاةِ وَمِن ذُرِّيَّتِي رَبَّنَا وَتَقَبَّلْ دُعَاءِ",
            transliteration = "Rabbij-'alni muqimas-salati wa min dhurriyyati Rabbana wa taqabbal du'a",
            english = "My Lord, make me an establisher of prayer, and from my descendants as well. Our Lord, and accept my supplication.",
            urdu = "اے میرے رب! مجھے اور میری اولاد کو نماز قائم کرنے والا بنا اور اے ہمارے رب! میری دعا قبول فرما۔",
            reference = "Surah Ibrahim 14:40"
        ),
        DailyDua(
            id = "family_righteous_child",
            category = "Parents & Family",
            title = "Asking for Righteous Offspring",
            arabic = "رَبِّ هَبْ لِي مِن لَّدُنكَ ذُرِّيَّةً طَيِّبَةً إِنَّكَ سَمِيعُ الدُّعَاءِ",
            transliteration = "Rabbi hab li min ladunka dhurriyyatan tayyibatan innaka Sami'ud-du'a",
            english = "My Lord, grant me from Yourself righteous offspring. Indeed, You are the Hearer of supplication.",
            urdu = "اے میرے رب! مجھے اپنے پاس سے پاکیزہ اولاد عطا فرما، بے شک تو دعا سننے والا ہے۔",
            reference = "Surah Ali 'Imran 3:38"
        ),

        // 48–50: Knowledge & Rizq (3)
        DailyDua(
            id = "knowledge_increase",
            category = "Knowledge & Rizq",
            title = "Increase Me in Knowledge",
            arabic = "رَّبِّ زِدْنِي عِلْمًا",
            transliteration = "Rabbi zidni 'ilma",
            english = "My Lord, increase me in knowledge.",
            urdu = "اے میرے رب! میرے علم میں اضافہ فرما۔",
            reference = "Surah Ta-Ha 20:114"
        ),
        DailyDua(
            id = "knowledge_expand_chest",
            category = "Knowledge & Rizq",
            title = "Confidence & Clarity of Speech",
            arabic = "رَبِّ اشْرَحْ لِي صَدْرِي، وَيَسِّرْ لِي أَمْرِي، وَاحْلُلْ عُقْدَةً مِّن لِّسَانِي يَفْقَهُوا قَوْلِي",
            transliteration = "Rabbish-rah li sadri, wa yassir li amri, wahlul 'uqdatan min lisani yafqahu qawli",
            english = "My Lord, expand for me my chest, ease for me my task, and untie the knot from my tongue so that they may understand my speech.",
            urdu = "اے میرے رب! میرا سینہ کھول دے، میرا کام آسان کر دے اور میری زبان کی گرہ کھول دے تاکہ لوگ میری بات سمجھ سکیں۔",
            reference = "Surah Ta-Ha 20:25–28"
        ),
        DailyDua(
            id = "rizq_barakah",
            category = "Knowledge & Rizq",
            title = "Barakah in Time & Provision",
            arabic = "اللَّهُمَّ بَارِكْ لِي فِي رِزْقِي، وَوَسِّعْ لِي فِي دَارِي، وَاغْفِرْ لِي ذَنْبِي",
            transliteration = "Allahumma barik li fi rizqi, wa wassi' li fi dari, waghfir li dhanbi",
            english = "O Allah, bless my provision, grant expanse and comfort in my home, and forgive my sins.",
            urdu = "اے اللہ! میرے رزق میں برکت دے، میرے گھر میں وسعت عطا فرما اور میرے گناہ بخش دے۔",
            reference = "Sunan at-Tirmidhi (adapted from Prophetic prayer)"
        ),

        // 51–54: Travel & Home (4)
        DailyDua(
            id = "travel_safar",
            category = "Travel & Home",
            title = "Dua for Journey / Travel",
            arabic = "سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَٰذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ وَإِنَّا إِلَىٰ رَبِّنَا لَمُنقَلِبُونَ",
            transliteration = "Subhanal-ladhi sakhkhara lana hadha wa ma kunna lahu muqrinin, wa inna ila Rabbina lamunqalibun",
            english = "Glory to Him who has subjected this to us, and we could never have subdued it ourselves; surely to our Lord we will return.",
            urdu = "پاک ہے وہ ذات جس نے اسے ہمارے تابع کر دیا اور یقیناً ہمیں اپنے رب کی طرف لوٹ کر جانا ہے۔",
            reference = "Surah Az-Zukhruf 43:13–14"
        ),
        DailyDua(
            id = "home_leave",
            category = "Travel & Home",
            title = "When Leaving Home",
            arabic = "بِسْمِ اللَّهِ تَوَكَّلْتُ عَلَى اللَّهِ، وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
            transliteration = "Bismillahi tawakkaltu 'alallah, wa la hawla wa la quwwata illa billah",
            english = "In the name of Allah, I place my trust in Allah; there is no might nor power except through Allah.",
            urdu = "اللہ کے نام کے ساتھ، میں نے اللہ پر بھروسہ کیا، نیکی کی طاقت اور برائی سے بچنے کی قوت اللہ ہی کی طرف سے ہے۔",
            reference = "Sunan Abi Dawud 5095"
        ),
        DailyDua(
            id = "home_enter",
            category = "Travel & Home",
            title = "When Entering Home",
            arabic = "اللَّهُمَّ إِنِّي أَسْأَلُكَ خَيْرَ الْمَوْلِجِ وَخَيْرَ الْمَخْرَجِ، بِسْمِ اللَّهِ وَلَجْنَا، وَبِسْمِ اللَّهِ خَرَجْنَا، وَعَلَى اللَّهِ رَبِّنَا تَوَكَّلْنَا",
            transliteration = "Allahumma inni as'aluka khayral-mawliji wa khayral-makhraj. Bismillahi walajna, wa bismillahi kharajna, wa 'alallahi Rabbina tawakkalna",
            english = "O Allah, I ask You for the best entry and the best exit. In the name of Allah we enter, in His name we leave, and upon Allah our Lord we rely.",
            urdu = "اے اللہ! میں تجھ سے بہتر داخل ہونے اور بہتر نکلنے کی دعا کرتا ہوں، اللہ کے نام سے ہم داخل ہوئے اور اسی پر بھروسہ کیا۔",
            reference = "Sunan Abi Dawud 5096"
        ),
        DailyDua(
            id = "travel_return",
            category = "Travel & Home",
            title = "Returning Safely from a Journey",
            arabic = "آيِبُونَ تَائِبُونَ عَابِدُونَ لِرَبِّنَا حَامِدُونَ",
            transliteration = "Ayibuna ta'ibuna 'abiduna li-Rabbina hamidun",
            english = "We return safely, repenting, worshipping, and praising our Lord.",
            urdu = "ہم لوٹنے والے، توبہ کرنے والے، عبادت کرنے والے اور اپنے رب کی حمد بیان کرنے والے ہیں۔",
            reference = "Sahih al-Bukhari 1797"
        ),

        // 55–56: Meals (2)
        DailyDua(
            id = "meal_before",
            category = "Meals",
            title = "Before Eating",
            arabic = "بِسْمِ اللَّهِ وَعَلَى بَرَكَةِ اللَّهِ",
            transliteration = "Bismillahi wa 'ala barakatillah",
            english = "In the name of Allah and with the blessings of Allah.",
            urdu = "اللہ کے نام کے ساتھ اور اللہ کی برکت پر۔",
            reference = "Hisnul Muslim"
        ),
        DailyDua(
            id = "meal_after",
            category = "Meals",
            title = "After Finishing a Meal",
            arabic = "الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنَا وَسَقَانَا وَجَعَلَنَا مُسْلِمِينَ",
            transliteration = "Alhamdulillahil-ladhi at'amana wa saqana wa ja'alana Muslimin",
            english = "All praise is for Allah who fed us, gave us drink, and made us Muslims.",
            urdu = "تمام تعریفیں اللہ کے لیے ہیں جس نے ہمیں کھلایا اور پلایا اور ہمیں مسلمان بنایا۔",
            reference = "Sunan Abi Dawud 3850"
        ),

        // 57–58: Rain & Gratitude (2)
        DailyDua(
            id = "rain_beneficial",
            category = "Rain & Gratitude",
            title = "When It Begins to Rain",
            arabic = "اللَّهُمَّ صَيِّبًا نَافِعًا",
            transliteration = "Allahumma sayyiban nafi'a",
            english = "O Allah, make it a beneficial and gentle rain.",
            urdu = "اے اللہ! اسے نفع بخش بارش بنا دے۔",
            reference = "Sahih al-Bukhari 1032"
        ),
        DailyDua(
            id = "gratitude_dhikr_help",
            category = "Rain & Gratitude",
            title = "Help in Remembrance & Gratitude",
            arabic = "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ، وَشُكْرِكَ، وَحُسْنِ عِبَادَتِكَ",
            transliteration = "Allahumma a'inni 'ala dhikrika, wa shukrika, wa husni 'ibadatik",
            english = "O Allah, help me to remember You, to be grateful to You, and to worship You in the best manner.",
            urdu = "اے اللہ! اپنے ذکر، اپنے شکر اور بہترین انداز میں اپنی عبادت پر میری مدد فرما۔",
            reference = "Sunan Abi Dawud 1522"
        ),

        // 59–64: Protection & Evil Eye (6)
        DailyDua(
            id = "prot_evil_eye_children",
            category = "Protection & Evil Eye",
            title = "Seeking Protection for Children",
            arabic = "أُعِيذُكُمَا بِكَلِمَاتِ اللَّهِ التَّامَّةِ مِنْ كُلِّ شَيْطَانٍ وَهَامَّةٍ، وَمِنْ كُلِّ عَيْنٍ لَامَّةٍ",
            transliteration = "U'idhukuma bikalimatillahit-tammati min kulli shaytanin wa hammah, wa min kulli 'aynin lammah",
            english = "I seek refuge for you in the perfect words of Allah from every devil and every poisonous creature, and from every harmful evil eye.",
            urdu = "میں تمہیں اللہ کے کامل کلمات کی پناہ میں دیتا ہوں ہر شیطان، ہر زہریلے جانور اور ہر بری نظر کے شر سے۔",
            reference = "Sahih al-Bukhari 3371"
        ),
        DailyDua(
            id = "prot_falaq_meaning",
            category = "Protection & Evil Eye",
            title = "Refuge from Envy & Darkness",
            arabic = "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ۝ مِن شَرِّ مَا خَلَقَ ۝ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ ۝ وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ۝ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ",
            transliteration = "Qul a'udhu biRabbil-falaq, min sharri ma khalaq, wa min sharri ghasiqin idha waqab, wa min sharrin-naffathati fil-'uqad, wa min sharri hasidin idha hasad",
            english = "Say: I seek refuge in the Lord of daybreak, from the evil of what He created, from the darkness when it settles, from those who blow on knots, and from the evil of an envier when he envies.",
            urdu = "کہہ دو میں صبح کے رب کی پناہ مانگتا ہوں ہر اس چیز کے شر سے جو اس نے پیدا کی، اندھیرے کے شر سے، گرہوں میں پھونکنے والوں اور حسد کرنے والے کے شر سے۔",
            reference = "Surah Al-Falaq 113:1–5",
            recommendedCount = 3
        ),
        DailyDua(
            id = "prot_nas_meaning",
            category = "Protection & Evil Eye",
            title = "Refuge from Whispering (Waswasa)",
            arabic = "قُلْ أَعُوذُ بِرَبِّ النَّاسِ ۝ مَلِكِ النَّاسِ ۝ إِلَٰهِ النَّاسِ ۝ مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ",
            transliteration = "Qul a'udhu biRabbin-nas, Malikin-nas, Ilahin-nas, min sharril-waswasil-khannas",
            english = "Say: I seek refuge in the Lord of mankind, the Sovereign of mankind, the God of mankind, from the evil of the retreating whisperer.",
            urdu = "کہہ دو میں لوگوں کے رب، لوگوں کے بادشاہ اور لوگوں کے معبود کی پناہ مانگتا ہوں پیچھے ہٹ جانے والے وسوسہ ڈالنے والے کے شر سے۔",
            reference = "Surah An-Nas 114:1–4",
            recommendedCount = 3
        ),
        DailyDua(
            id = "prot_blessing_against_eye",
            category = "Protection & Evil Eye",
            title = "Upon Seeing Something Admirable",
            arabic = "مَا شَاءَ اللَّهُ لَا قُوَّةَ إِلَّا بِاللَّهِ، اللَّهُمَّ بَارِكْ فِيهِ",
            transliteration = "Ma sha'Allah la quwwata illa billah, Allahumma barik fih",
            english = "What Allah wills; there is no power except through Allah. O Allah, place blessing in it.",
            urdu = "جو اللہ نے چاہا، طاقت صرف اللہ ہی کی طرف سے ہے، اے اللہ! اس میں برکت عطا فرما۔",
            reference = "Surah Al-Kahf 18:39 & Sunan Ibn Majah 3509"
        ),
        DailyDua(
            id = "prot_calamity",
            category = "Protection & Evil Eye",
            title = "Upon Hearing Bad News or Loss",
            arabic = "إِنَّا لِلَّهِ وَإِنَّا إِلَيْهِ رَاجِعُونَ، اللَّهُمَّ أْجُرْنِي فِي مُصِيبَتِي وَأَخْلِفْ لِي خَيْرًا مِنْهَا",
            transliteration = "Inna lillahi wa inna ilayhi raji'un, Allahumma'jurni fi musibati wa akhlif li khayran minha",
            english = "Surely to Allah we belong and to Him we shall return. O Allah, reward me in my affliction and replace it with something better.",
            urdu = "بے شک ہم اللہ ہی کے ہیں اور اسی کی طرف لوٹ کر جانے والے ہیں۔ اے اللہ! مجھے میری مصیبت پر اجر دے اور اس سے بہتر بدلہ عطا فرما۔",
            reference = "Sahih Muslim 918"
        ),
        DailyDua(
            id = "prot_sudden_loss",
            category = "Protection & Evil Eye",
            title = "Preserving Blessings & Health",
            arabic = "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنْ زَوَالِ نِعْمَتِكَ، وَتَحَوُّلِ عَافِيَتِكَ، وَفُجَاءَةِ نِقْمَتِكَ، وَجَمِيعِ سَخَطِكَ",
            transliteration = "Allahumma inni a'udhu bika min zawali ni'matik, wa tahawwuli 'afiyatik, wa fuja'ati niqmatik, wa jami'i sakhatik",
            english = "O Allah, I seek refuge in You from the decline of Your blessing, the departure of Your wellbeing, Your sudden displeasure, and all of Your wrath.",
            urdu = "اے اللہ! میں تیری پناہ مانگتا ہوں تیری نعمت کے زوال، تیری عافیت کے پلٹ جانے، تیرے اچانک عذاب اور تیری ہر ناراضی سے۔",
            reference = "Sahih Muslim 2739"
        ),

        // 65–69: Istikhara & Decisions (5)
        DailyDua(
            id = "istikhara_short",
            category = "Istikhara & Decisions",
            title = "Core Supplication of Istikhara",
            arabic = "اللَّهُمَّ إِنِّي أَسْتَخِيرُكَ بِعِلْمِكَ، وَأَسْتَقْدِرُكَ بِقُدْرَتِكَ، وَأَسْأَلُكَ مِنْ فَضْلِكَ الْعَظِيمِ، فَإِنَّكَ تَقْدِرُ وَلَا أَقْدِرُ، وَتَعْلَمُ وَلَا أَعْلَمُ، وَأَنْتَ عَلَّامُ الْغُيُوبِ",
            transliteration = "Allahumma inni astakhiruka bi'ilmik, wa astaqdiruka biqudratik, wa as'aluka min fadlikal-'azim, fa innaka taqdiru wa la aqdir, wa ta'lamu wa la a'lam, wa Anta 'Allamul-ghuyub",
            english = "O Allah, I seek Your guidance by Your knowledge and Your strength by Your power, and I ask You of Your great bounty; You have power and I do not, You know and I do not, and You are the Knower of the unseen.",
            urdu = "اے اللہ! میں تیرے علم سے تجھ سے خیر طلب کرتا ہوں اور تیری قدرت سے طاقت مانگتا ہوں، تو قدرت رکھتا ہے اور میں نہیں، تو جانتا ہے اور میں نہیں، تو غیبوں کو خوب جاننے والا ہے۔",
            reference = "Sahih al-Bukhari 1162"
        ),
        DailyDua(
            id = "istikhara_decree",
            category = "Istikhara & Decisions",
            title = "Accepting What Is Best (Istikhara)",
            arabic = "اللَّهُمَّ فَاقْدُرْ لِيَ الْخَيْرَ حَيْثُ كَانَ، ثُمَّ رَضِّنِي بِهِ",
            transliteration = "Allahumma faqdur liyal-khayra haythu kana, thumma raddini bih",
            english = "O Allah, ordain for me what is good wherever it may be, and then make me content with it.",
            urdu = "اے اللہ! جہاں بھی میرے لیے خیر ہو اسے مقدر فرما دے اور پھر مجھے اس پر راضی بھی کر دے۔",
            reference = "Sahih al-Bukhari 1162"
        ),
        DailyDua(
            id = "decision_guidance_straight",
            category = "Istikhara & Decisions",
            title = "Guidance & Uprightness",
            arabic = "اللَّهُمَّ اهْدِنِي وَسَدِّدْنِي",
            transliteration = "Allahummah-dini wa saddidni",
            english = "O Allah, guide me and keep me firm upon what is right.",
            urdu = "اے اللہ! مجھے ہدایت دے اور مجھے درست راہ پر قائم رکھ۔",
            reference = "Sahih Muslim 2725"
        ),
        DailyDua(
            id = "decision_good_end",
            category = "Istikhara & Decisions",
            title = "Best Outcome in All Affairs",
            arabic = "اللَّهُمَّ أَحْسِنْ عَاقِبَتَنَا فِي الْأُمُورِ كُلِّهَا، وَأَجِرْنَا مِنْ خِزْيِ الدُّنْيَا وَعَذَابِ الْآخِرَةِ",
            transliteration = "Allahumma ahsin 'aqibatana fil-umuri kulliha, wa ajirna min khizyid-dunya wa 'adhabil-akhirah",
            english = "O Allah, make our outcome in all matters good, and save us from humiliation in this world and punishment in the Hereafter.",
            urdu = "اے اللہ! ہمارے تمام معاملات کا انجام بہتر فرما اور ہمیں دنیا کی رسوائی اور آخرت کے عذاب سے محفوظ رکھ۔",
            reference = "Musnad Ahmad 17628"
        ),
        DailyDua(
            id = "decision_kahf_youth",
            category = "Istikhara & Decisions",
            title = "Guidance & Mercy in Tough Choices",
            arabic = "رَبَّنَا آتِنَا مِن لَّدُنكَ رَحْمَةً وَهَيِّئْ لَنَا مِنْ أَمْرِنَا رَشَدًا",
            transliteration = "Rabbana atina min ladunka rahmatan wa hayyi' lana min amrina rashada",
            english = "Our Lord, grant us mercy from Yourself and prepare for us from our affair right guidance.",
            urdu = "اے ہمارے رب! ہمیں اپنے پاس سے رحمت عطا فرما اور ہمارے کام میں ہمارے لیے ہدایت اور درستگی کے اسباب پیدا فرما۔",
            reference = "Surah Al-Kahf 18:10"
        ),

        // 70–75: Character & Heart (6)
        DailyDua(
            id = "heart_best_manners",
            category = "Character & Heart",
            title = "Guidance to the Best Character",
            arabic = "اللَّهُمَّ اهْدِنِي لِأَحْسَنِ الْأَخْلَاقِ لَا يَهْدِي لِأَحْسَنِهَا إِلَّا أَنْتَ، وَاصْرِفْ عَنِّي سَيِّئَهَا لَا يَصْرِفُ عَنِّي سَيِّئَهَا إِلَّا أَنْتَ",
            transliteration = "Allahummah-dini li-ahsanil-akhlaqi la yahdi li-ahsaniha illa Anta, wasrif 'anni sayyi'aha la yasrifu 'anni sayyi'aha illa Anta",
            english = "O Allah, guide me to the finest character, for none guides to it except You; and turn away from me bad character, for none turns it away except You.",
            urdu = "اے اللہ! مجھے بہترین اخلاق کی ہدایت دے، تیرے سوا کوئی اس کی رہنمائی نہیں کرتا، اور مجھ سے برے اخلاق دور کر دے۔",
            reference = "Sahih Muslim 771"
        ),
        DailyDua(
            id = "heart_beauty_character",
            category = "Character & Heart",
            title = "Beauty Inside & Out",
            arabic = "اللَّهُمَّ كَمَا حَسَّنْتَ خَلْقِي فَحَسِّنْ خُلُقِي",
            transliteration = "Allahumma kama hassanta khalqi fahassin khuluqi",
            english = "O Allah, just as You have perfected my creation, perfect my character too.",
            urdu = "اے اللہ! جس طرح تو نے میری صورت خوبصورت بنائی ہے اسی طرح میرے اخلاق بھی خوبصورت بنا دے۔",
            reference = "Musnad Ahmad 3823"
        ),
        DailyDua(
            id = "heart_taqwa_purify",
            category = "Character & Heart",
            title = "Purifying the Soul (Tazkiyah)",
            arabic = "اللَّهُمَّ آتِ نَفْسِي تَقْوَاهَا، وَزَكِّهَا أَنْتَ خَيْرُ مَنْ زَكَّاهَا، أَنْتَ وَلِيُّهَا وَمَوْلَاهَا",
            transliteration = "Allahumma ati nafsi taqwaha, wa zakkiha Anta khayru man zakkaha, Anta waliyyuha wa mawlaha",
            english = "O Allah, grant my soul its piety and purify it; You are the best to purify it, and You are its Guardian and Master.",
            urdu = "اے اللہ! میرے نفس کو تقویٰ عطا فرما اور اسے پاک کر دے، تو سب سے بہتر پاک کرنے والا اور اس کا ولی و آقا ہے۔",
            reference = "Sahih Muslim 2722"
        ),
        DailyDua(
            id = "heart_no_grudge",
            category = "Character & Heart",
            title = "A Heart Free of Resentment",
            arabic = "رَبَّنَا اغْفِرْ لَنَا وَلِإِخْوَانِنَا الَّذِينَ سَبَقُونَا بِالْإِيمَانِ وَلَا تَجْعَلْ فِي قُلُوبِنَا غِلًّا لِّلَّذِينَ آمَنُوا",
            transliteration = "Rabbanagh-fir lana wa li-ikhwaninal-ladhina sabaquna bil-iman, wa la taj'al fi qulubina ghillan lilladhina amanu",
            english = "Our Lord, forgive us and our brothers who preceded us in faith, and put not in our hearts any resentment toward those who believe.",
            urdu = "اے ہمارے رب! ہمیں اور ہمارے ان بھائیوں کو بخش دے جو ایمان میں ہم سے پہلے گزرے اور ہمارے دلوں میں ایمان والوں کے لیے کوئی کینہ نہ رکھ۔",
            reference = "Surah Al-Hashr 59:10"
        ),
        DailyDua(
            id = "heart_love_of_allah",
            category = "Character & Heart",
            title = "Asking for Allah's Love",
            arabic = "اللَّهُمَّ إِنِّي أَسْأَلُكَ حُبَّكَ وَحُبَّ مَنْ يُحِبُّكَ وَالْعَمَلَ الَّذِي يُبَلِّغُنِي حُبَّكَ",
            transliteration = "Allahumma inni as'aluka hubbaka wa hubba man yuhibbuka wal-'amalal-ladhi yuballighuni hubbak",
            english = "O Allah, I ask You for Your love, the love of those who love You, and the deeds that bring me closer to Your love.",
            urdu = "اے اللہ! میں تجھ سے تیری محبت، تجھ سے محبت کرنے والوں کی محبت اور اس عمل کی توفیق مانگتا ہوں جو مجھے تیری محبت تک پہنچا دے۔",
            reference = "Jami' at-Tirmidhi 3490"
        ),
        DailyDua(
            id = "heart_light_everywhere",
            category = "Character & Heart",
            title = "Light in the Heart & Path",
            arabic = "اللَّهُمَّ اجْعَلْ فِي قَلْبِي نُورًا، وَفِي لِسَانِي نُورًا، وَفِي سَمْعِي نُورًا، وَفِي بَصَرِي نُورًا",
            transliteration = "Allahummaj-'al fi qalbi nura, wa fi lisani nura, wa fi sam'i nura, wa fi basari nura",
            english = "O Allah, place light in my heart, light upon my tongue, light in my hearing, and light in my sight.",
            urdu = "اے اللہ! میرے دل میں نور، میری زبان میں نور، میری سماعت میں نور اور میری بینائی میں نور پیدا فرما۔",
            reference = "Sahih Muslim 763"
        ),

        // 76–80: Additional Rabbana & Qur'anic Duas (5)
        DailyDua(
            id = "rabbana_die_muslim",
            category = "Rabbana Duas",
            title = "Ending Life Upon Islam",
            arabic = "تَوَفَّنِي مُسْلِمًا وَأَلْحِقْنِي بِالصَّالِحِينَ",
            transliteration = "Tawaffani Musliman wa alhiqni bis-salihin",
            english = "Cause me to die a Muslim and join me with the righteous.",
            urdu = "مجھے اسلام کی حالت میں وفات دے اور مجھے نیک لوگوں کے ساتھ ملا دے۔",
            reference = "Surah Yusuf 12:101"
        ),
        DailyDua(
            id = "rabbana_light_complete",
            category = "Rabbana Duas",
            title = "Perfecting Our Light & Forgiving Us",
            arabic = "رَبَّنَا أَتْمِمْ لَنَا نُورَنَا وَاغْفِرْ لَنَا إِنَّكَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ",
            transliteration = "Rabbana atmim lana nurana waghfir lana innaka 'ala kulli shay'in Qadir",
            english = "Our Lord, perfect for us our light and forgive us. Indeed, You are over all things competent.",
            urdu = "اے ہمارے رب! ہمارے لیے ہمارا نور پورا فرما اور ہمیں بخش دے، بے شک تو ہر چیز پر قادر ہے۔",
            reference = "Surah At-Tahrim 66:8"
        ),
        DailyDua(
            id = "rabbana_truthful_entry",
            category = "Rabbana Duas",
            title = "Sound Entry & Honourable Exit",
            arabic = "رَّبِّ أَدْخِلْنِي مُدْخَلَ صِدْقٍ وَأَخْرِجْنِي مُخْرَجَ صِدْقٍ وَاجْعَل لِّي مِن لَّدُنكَ سُلْطَانًا نَّصِيرًا",
            transliteration = "Rabbi adkhilni mudkhala sidqin wa akhrijni mukhraja sidqin waj-'al li min ladunka sultanan nasira",
            english = "My Lord, cause me to enter a sound entrance and exit a sound exit, and grant me from Yourself a supporting authority.",
            urdu = "اے میرے رب! مجھے سچائی کے ساتھ داخل فرما اور سچائی کے ساتھ نکال، اور اپنے پاس سے میرے لیے مددگار قوت عطا فرما۔",
            reference = "Surah Al-Isra 17:80"
        ),
        DailyDua(
            id = "rabbana_wisdom_righteous",
            category = "Rabbana Duas",
            title = "Wisdom & Truthful Legacy",
            arabic = "رَبِّ هَبْ لِي حُكْمًا وَأَلْحِقْنِي بِالصَّالِحِينَ",
            transliteration = "Rabbi hab li hukman wa alhiqni bis-salihin",
            english = "My Lord, grant me sound wisdom and join me with the righteous.",
            urdu = "اے میرے رب! مجھے حکمت و دانائی عطا فرما اور مجھے صالحین میں شامل کر۔",
            reference = "Surah Ash-Shu'ara 26:83"
        ),
        DailyDua(
            id = "rabbana_shelter_hell",
            category = "Rabbana Duas",
            title = "Averting the Torment of Hellfire",
            arabic = "رَبَّنَا اصْرِفْ عَنَّا عَذَابَ جَهَنَّمَ إِنَّ عَذَابَهَا كَانَ غَرَامًا",
            transliteration = "Rabbanas-rif 'anna 'adhaba Jahannama inna 'adhabaha kana gharama",
            english = "Our Lord, avert from us the punishment of Hell; indeed, its punishment is ever adhering.",
            urdu = "اے ہمارے رب! ہم سے جہنم کا عذاب دور کر دے، بے شک اس کا عذاب چمٹ جانے والا ہے۔",
            reference = "Surah Al-Furqan 25:65"
        ),

        // 81–86: Daily Sunnah Essentials (6)
        DailyDua(
            id = "dua_sneeze_alhamdulillah",
            category = "Rain & Gratitude",
            title = "Upon Sneezing & Responding",
            arabic = "الْحَمْدُ لِلَّهِ ۝ يَرْحَمُكَ اللَّهُ ۝ يَهْدِيكُمُ اللَّهُ وَيُصْلِحُ بَالَكُمْ",
            transliteration = "Alhamdulillah • Yarhamukallah • Yahdikumullahu wa yuslihu balakum",
            english = "All praise is for Allah • May Allah have mercy on you • May Allah guide you and set right your affairs.",
            urdu = "تمام تعریف اللہ کے لیے ہے • اللہ تم پر رحم کرے • اللہ تمہیں ہدایت دے اور تمہارا حال سنوار دے۔",
            reference = "Sahih al-Bukhari 6224"
        ),
        DailyDua(
            id = "dua_mirror",
            category = "Character & Heart",
            title = "When Looking in the Mirror",
            arabic = "الْحَمْدُ لِلَّهِ، اللَّهُمَّ كَمَا حَسَّنْتَ خَلْقِي فَحَسِّنْ خُلُقِي",
            transliteration = "Alhamdulillah, Allahumma kama hassanta khalqi fahassin khuluqi",
            english = "All praise is for Allah. O Allah, just as You made my appearance good, make my character good as well.",
            urdu = "تمام تعریف اللہ کے لیے ہے، اے اللہ! جیسے تو نے میری خلقت اچھی بنائی ویسے میرے اخلاق بھی اچھے بنا۔",
            reference = "Hisnul Muslim"
        ),
        DailyDua(
            id = "dua_new_clothes",
            category = "Rain & Gratitude",
            title = "When Wearing New Clothes",
            arabic = "الْحَمْدُ لِلَّهِ الَّذِي كَسَانِي هَٰذَا وَرَزَقَنِيهِ مِنْ غَيْرِ حَوْلٍ مِنِّي وَلَا قُوَّةٍ",
            transliteration = "Alhamdulillahil-ladhi kasani hadha wa razaqanihi min ghayri hawlin minni wa la quwwah",
            english = "All praise is for Allah who has clothed me with this and provided it for me without any might or power from myself.",
            urdu = "تمام تعریف اللہ کے لیے ہے جس نے مجھے یہ پہنایا اور میری کسی طاقت و قوت کے بغیر مجھے عطا فرمایا۔",
            reference = "Sunan Abi Dawud 4023"
        ),
        DailyDua(
            id = "dua_iftar_fast",
            category = "Meals",
            title = "Upon Breaking the Fast (Iftar)",
            arabic = "ذَهَبَ الظَّمَأُ وَابْتَلَّتِ الْعُرُوقُ، وَثَبَتَ الْأَجْرُ إِنْ شَاءَ اللَّهُ",
            transliteration = "Dhahabaz-zama'u wabtallatil-'uruq, wa thabatal-ajru in sha'Allah",
            english = "The thirst is gone, the veins are moistened, and the reward is assured, if Allah wills.",
            urdu = "پیاس بجھ گئی، رگیں تر ہو گئیں اور ان شاء اللہ اجر ثابت ہو گیا۔",
            reference = "Sunan Abi Dawud 2357"
        ),
        DailyDua(
            id = "dua_thunder_rain",
            category = "Rain & Gratitude",
            title = "Upon Hearing Thunder",
            arabic = "سُبْحَانَ الَّذِي يُسَبِّحُ الرَّعْدُ بِحَمْدِهِ وَالْمَلَائِكَةُ مِنْ خِيفَتِهِ",
            transliteration = "Subhanal-ladhi yusabbihur-ra'du bihamdihi wal-mala'ikatu min khifatih",
            english = "Glory be to Him whom thunder glorifies with His praise, and the angels out of awe of Him.",
            urdu = "پاک ہے وہ ذات جس کی حمد کے ساتھ گرج اور فرشتے اس کے خوف سے تسبیح بیان کرتے ہیں۔",
            reference = "Al-Muwatta 1811"
        ),
        DailyDua(
            id = "dua_gather_kaffarah",
            category = "Forgiveness",
            title = "Closing a Gathering (Kaffaratul Majlis)",
            arabic = "سُبْحَانَكَ اللَّهُمَّ وَبِحَمْدِكَ، أَشْهَدُ أَنْ لَا إِلَٰهَ إِلَّا أَنْتَ، أَسْتَغْفِرُكَ وَأَتُوبُ إِلَيْكَ",
            transliteration = "Subhanakallahumma wa bihamdika, ash-hadu an la ilaha illa Anta, astaghfiruka wa atubu ilayk",
            english = "Glory be to You, O Allah, and praise be to You. I bear witness that none is worthy of worship except You; I seek Your forgiveness and repent to You.",
            urdu = "اے اللہ! تو اپنی حمد کے ساتھ پاک ہے، میں گواہی دیتا ہوں کہ تیرے سوا کوئی معبود نہیں، میں تجھ سے بخشش مانگتا اور تیری طرف توبہ کرتا ہوں۔",
            reference = "Jami' at-Tirmidhi 3433"
        )
    )
}
