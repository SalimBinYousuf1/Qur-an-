package com.example.feature.hub

import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import com.example.R
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit

data class AllahName(
    val number: Int,
    val arabic: String,
    val transliteration: String,
    val meaning: String,
    val reflection: String
)

data class DuroodEntry(
    val id: String,
    val title: String,
    val arabic: String,
    val transliteration: String,
    val english: String,
    val urdu: String,
    val virtue: String
)

data class TasbihPreset(
    val id: String,
    val arabic: String,
    val transliteration: String,
    val meaning: String,
    val recommendedTarget: Int
)

data class FastingDua(
    val title: String,
    val arabic: String,
    val transliteration: String,
    val english: String,
    val urdu: String
)

data class WallpaperItem(
    val id: String,
    val title: String,
    val subtitle: String,
    @DrawableRes val drawableRes: Int
)

data class RingtoneItem(
    val id: String,
    val title: String,
    val category: String,
    val durationLabel: String,
    @RawRes val rawRes: Int
)

data class IslamicEventDef(
    val title: String,
    val hijriMonth: Int,
    val hijriDay: Int,
    val description: String
)

data class UpcomingIslamicEvent(
    val title: String,
    val hijriLabel: String,
    val gregorianDate: LocalDate,
    val daysAway: Long,
    val description: String
)

data class ZakatResult(
    val totalAssets: Double,
    val deductibleLiabilities: Double,
    val netZakatableWealth: Double,
    val nisabThreshold: Double,
    val isEligible: Boolean,
    val zakatDue: Double
)

object ZakatCalculator {
    const val GOLD_NISAB_GRAMS = 87.48
    const val SILVER_NISAB_GRAMS = 612.36

    fun calculate(
        cash: Double,
        goldValue: Double,
        silverValue: Double,
        investments: Double,
        businessStock: Double,
        receivables: Double,
        debts: Double,
        nisabThreshold: Double
    ): ZakatResult {
        val total = (cash + goldValue + silverValue + investments + businessStock + receivables).coerceAtLeast(0.0)
        val liabilities = debts.coerceAtLeast(0.0)
        val net = (total - liabilities).coerceAtLeast(0.0)
        val eligible = net >= nisabThreshold && nisabThreshold > 0.0
        val due = if (eligible) net * 0.025 else 0.0
        return ZakatResult(
            totalAssets = total,
            deductibleLiabilities = liabilities,
            netZakatableWealth = net,
            nisabThreshold = nisabThreshold,
            isEligible = eligible,
            zakatDue = due
        )
    }
}

object IslamicHubData {

    val allahNames: List<AllahName> = listOf(
        AllahName(1, "ٱلرَّحْمَٰنُ", "Ar-Rahman", "The Most Merciful", "Encompasses all creation with boundless mercy."),
        AllahName(2, "ٱلرَّحِيمُ", "Ar-Rahim", "The Most Compassionate", "Showers special, lasting mercy upon the believers."),
        AllahName(3, "ٱلْمَلِكُ", "Al-Malik", "The King and Owner of Dominion", "Sovereign Ruler over all that exists."),
        AllahName(4, "ٱلْقُدُّوسُ", "Al-Quddus", "The Absolutely Pure", "Free from every imperfection and flaw."),
        AllahName(5, "ٱلسَّلَامُ", "As-Salam", "The Source of Peace", "Grants serenity, safety, and wholeness to hearts."),
        AllahName(6, "ٱلْمُؤْمِنُ", "Al-Mu'min", "The One Who Gives Emaan and Security", "Inspires faith and shields from fear."),
        AllahName(7, "ٱلْمُهَيْمِنُ", "Al-Muhaymin", "The Guardian and Overseer", "Watches over and protects all creation."),
        AllahName(8, "ٱلْعَزِيزُ", "Al-Aziz", "The Almighty", "Supreme in strength, honor, and dignity."),
        AllahName(9, "ٱلْجَبَّارُ", "Al-Jabbar", "The Compeller and Restorer", "Mends broken hearts and sets right what is broken."),
        AllahName(10, "ٱلْمُتَكَبِّرُ", "Al-Mutakabbir", "The Supreme, The Majestic", "Above every comparison in greatness."),
        AllahName(11, "ٱلْخَالِقُ", "Al-Khaliq", "The Creator", "Brings everything into existence from nothing."),
        AllahName(12, "ٱلْبَارِئُ", "Al-Bari'", "The Evolver", "Forms creation harmoniously with perfect balance."),
        AllahName(13, "ٱلْمُصَوِّرُ", "Al-Musawwir", "The Fashioner", "Shapes every creature with unique beauty."),
        AllahName(14, "ٱلْغَفَّارُ", "Al-Ghaffar", "The All-Forgiving", "Repeatedly forgives sins for those who repent."),
        AllahName(15, "ٱلْقَهَّارُ", "Al-Qahhar", "The Subduer", "Prevails over all creation with absolute authority."),
        AllahName(16, "ٱلْوَهَّابُ", "Al-Wahhab", "The Giver of Gifts", "Bestows favors freely without expecting return."),
        AllahName(17, "ٱلرَّزَّاقُ", "Ar-Razzaq", "The Provider", "Sustains every living soul physically and spiritually."),
        AllahName(18, "ٱلْفَتَّاحُ", "Al-Fattah", "The Opener", "Unlocks doors of mercy, guidance, and relief."),
        AllahName(19, "ٱلْعَلِيمُ", "Al-Alim", "The All-Knowing", "Knows the seen and the hidden secrets of hearts."),
        AllahName(20, "ٱلْقَابِضُ", "Al-Qabid", "The Withholder", "Withholds by wisdom to draw servants closer."),
        AllahName(21, "ٱلْبَاسِطُ", "Al-Basit", "The Extender", "Expands provision, hearts, and ease abundantly."),
        AllahName(22, "ٱلْخَافِضُ", "Al-Khafid", "The Reducer", "Humbles arrogance and brings down injustice."),
        AllahName(23, "ٱلرَّافِعُ", "Ar-Rafi'", "The Exalter", "Elevates believers in faith, honor, and station."),
        AllahName(24, "ٱلْمُعِزُّ", "Al-Mu'izz", "The Honorer", "Grants true dignity through obedience and trust."),
        AllahName(25, "ٱلْمُذِلُّ", "Al-Mudhill", "The Dishonorer", "Brings humility to prideful rebellion."),
        AllahName(26, "ٱلسَّمِيعُ", "As-Sami'", "The All-Hearing", "Hears every whisper, prayer, and silent plea."),
        AllahName(27, "ٱلْبَصِيرُ", "Al-Basir", "The All-Seeing", "Sees every detail across darkness and light."),
        AllahName(28, "ٱلْحَكَمُ", "Al-Hakam", "The Judge", "Decides with absolute truth and equity."),
        AllahName(29, "ٱلْعَدْلُ", "Al-Adl", "The Utterly Just", "Never wrongs a soul by even an atom's weight."),
        AllahName(30, "ٱللَّطِيفُ", "Al-Latif", "The Subtle One, The Most Gentle", "Brings ease through gentle, unseen ways."),
        AllahName(31, "ٱلْخَبِيرُ", "Al-Khabir", "The All-Aware", "Aware of the innermost truth of every matter."),
        AllahName(32, "ٱلْحَلِيمُ", "Al-Halim", "The Most Forbearing", "Grants time and mercy instead of hasty punishment."),
        AllahName(33, "ٱلْعَظِيمُ", "Al-Azim", "The Magnificent", "Infinitely great beyond human comprehension."),
        AllahName(34, "ٱلْغَفُورُ", "Al-Ghafur", "The Forgiving", "Conceals faults and erases sins completely."),
        AllahName(35, "ٱلشَّكُورُ", "Ash-Shakur", "The Most Appreciative", "Rewards the smallest sincere deed abundantly."),
        AllahName(36, "ٱلْعَلِيُّ", "Al-Aliyy", "The Most High", "Exalted above all creation in essence and status."),
        AllahName(37, "ٱلْكَبِيرُ", "Al-Kabir", "The Most Great", "Greater than every fear, trial, or worldly power."),
        AllahName(38, "ٱلْحَفِيظُ", "Al-Hafiz", "The Preserver", "Safeguards faith, deeds, and creation faithfully."),
        AllahName(39, "ٱلْمُقِيتُ", "Al-Muqit", "The Sustainer", "Nourishes both the body and the weary soul."),
        AllahName(40, "ٱلْحَسِيبُ", "Al-Hasib", "The Reckoner", "Sufficient for His servants and exact in account."),
        AllahName(41, "ٱلْجَلِيلُ", "Al-Jalil", "The Majestic", "Worthy of deepest awe, reverence, and love."),
        AllahName(42, "ٱلْكَرِيمُ", "Al-Karim", "The Most Generous", "Gives endlessly with honor and kindness."),
        AllahName(43, "ٱلرَّقِيبُ", "Ar-Raqib", "The Watchful", "Ever attentive to every moment of our lives."),
        AllahName(44, "ٱلْمُجِيبُ", "Al-Mujib", "The Responsive One", "Answers sincere supplications with wisdom."),
        AllahName(45, "ٱلْوَاسِعُ", "Al-Wasi'", "The All-Encompassing", "Vast in mercy, knowledge, and provision."),
        AllahName(46, "ٱلْحَكِيمُ", "Al-Hakim", "The All-Wise", "Places everything in its most perfect place."),
        AllahName(47, "ٱلْوَدُودُ", "Al-Wadud", "The Most Loving", "Loves His righteous servants deeply and tenderly."),
        AllahName(48, "ٱلْمَجِيدُ", "Al-Majid", "The Glorious", "Overflowing with nobility, honor, and grace."),
        AllahName(49, "ٱلْبَاعِثُ", "Al-Ba'ith", "The Resurrector", "Revives dead hearts and raises all on the Last Day."),
        AllahName(50, "ٱلشَّهِيدُ", "Ash-Shahid", "The All-Witnessing", "Present witness to every truth and sacrifice."),
        AllahName(51, "ٱلْحَقُّ", "Al-Haqq", "The Absolute Truth", "The eternal reality that never fades."),
        AllahName(52, "ٱلْوَكِيلُ", "Al-Wakil", "The Trustee", "The safest guardian to entrust all affairs to."),
        AllahName(53, "ٱلْقَوِيُّ", "Al-Qawiyy", "The All-Strong", "Possesses limitless power that never tires."),
        AllahName(54, "ٱلْمَتِينُ", "Al-Matin", "The Firm, The Steadfast", "Unshakable in strength and promise."),
        AllahName(55, "ٱلْوَلِيُّ", "Al-Waliyy", "The Protecting Associate", "Close friend and helper of those who believe."),
        AllahName(56, "ٱلْحَمِيدُ", "Al-Hamid", "The Praiseworthy", "Deserving of all praise in ease and hardship."),
        AllahName(57, "ٱلْمُحْصِي", "Al-Muhsi", "The All-Enumerating", "Knows the exact count of every breath and deed."),
        AllahName(58, "ٱلْمُبْدِئُ", "Al-Mubdi'", "The Originator", "Begins creation with perfect mastery."),
        AllahName(59, "ٱلْمُعِيدُ", "Al-Mu'id", "The Restorer", "Brings life back after decay and loss."),
        AllahName(60, "ٱلْمُحْيِي", "Al-Muhyi", "The Giver of Life", "Grants life to earth, bodies, and believing hearts."),
        AllahName(61, "ٱلْمُمِيتُ", "Al-Mumit", "The Bringer of Death", "Appoints the term of every living being."),
        AllahName(62, "ٱلْحَيُّ", "Al-Hayy", "The Ever-Living", "Alive eternally without beginning or end."),
        AllahName(63, "ٱلْقَيُّومُ", "Al-Qayyum", "The Sustainer of All", "Upholds the heavens and earth effortlessly."),
        AllahName(64, "ٱلْوَاجِدُ", "Al-Wajid", "The Finder, The Perceiver", "Self-sufficient, lacking nothing whatsoever."),
        AllahName(65, "ٱلْمَاجِدُ", "Al-Majid", "The Illustrious", "Resplendent in perfection and generosity."),
        AllahName(66, "ٱلْوَاحِدُ", "Al-Wahid", "The One", "Unique and indivisible in His essence."),
        AllahName(67, "ٱلْأَحَدُ", "Al-Ahad", "The Unique, The Only One", "None is comparable or equal unto Him."),
        AllahName(68, "ٱلصَّمَدُ", "As-Samad", "The Eternal Refuge", "All creation turns to Him in every need."),
        AllahName(69, "ٱلْقَادِرُ", "Al-Qadir", "The Omnipotent", "Able to do all things with perfect measure."),
        AllahName(70, "ٱلْمُقْتَدِرُ", "Al-Muqtadir", "The Creator of All Power", "Executes His decree effortlessly."),
        AllahName(71, "ٱلْمُقَدِّمُ", "Al-Muqaddim", "The Expediter", "Brings forward whom and what He wills in wisdom."),
        AllahName(72, "ٱلْمُؤَخِّرُ", "Al-Mu'akhkhir", "The Delayer", "Delays matters to their finest appointed time."),
        AllahName(73, "ٱلْأَوَّلُ", "Al-Awwal", "The First", "Existed before all time and creation."),
        AllahName(74, "ٱلْآخِرُ", "Al-Akhir", "The Last", "Remains eternally after all passes away."),
        AllahName(75, "ٱلظَّاهِرُ", "Az-Zahir", "The Manifest", "Evident through His clear signs across creation."),
        AllahName(76, "ٱلْبَاطِنُ", "Al-Batin", "The Hidden", "Closer than the jugular vein, unseen to eyes."),
        AllahName(77, "ٱلْوَالِي", "Al-Wali", "The Governor", "Directs and manages every affair seamlessly."),
        AllahName(78, "ٱلْمُتَعَالِي", "Al-Muta'ali", "The Self-Exalted", "Far above every worldly limitation."),
        AllahName(79, "ٱلْبَرُّ", "Al-Barr", "The Source of Goodness", "Kind, gentle, and generous to His servants."),
        AllahName(80, "ٱلتَّوَّابُ", "At-Tawwab", "The Ever-Pardoning", "Accepts repentance every time a heart returns."),
        AllahName(81, "ٱلْمُنْتَقِمُ", "Al-Muntaqim", "The Avenger", "Holds persistent oppression strictly to account."),
        AllahName(82, "ٱلْعَفُوُّ", "Al-Afuww", "The Pardoner", "Completely wipes away the very trace of sin."),
        AllahName(83, "ٱلرَّءُوفُ", "Ar-Ra'uf", "The Most Kind", "Overflowing with deep compassion and tenderness."),
        AllahName(84, "مَالِكُ ٱلْمُلْكِ", "Malik-ul-Mulk", "Master of the Kingdom", "Bestows and withdraws sovereignty as He wills."),
        AllahName(85, "ذُو ٱلْجَلَالِ وَٱلْإِكْرَامِ", "Dhul-Jalali wal-Ikram", "Lord of Majesty and Bounty", "United in awe-inspiring greatness and generosity."),
        AllahName(86, "ٱلْمُقْسِطُ", "Al-Muqsit", "The Equitable", "Establishes perfect fairness and restores rights."),
        AllahName(87, "ٱلْجَامِعُ", "Al-Jami'", "The Gatherer", "Unites hearts and gathers all on the Day of Judgment."),
        AllahName(88, "ٱلْغَنِيُّ", "Al-Ghaniyy", "The Self-Sufficient", "Completely independent and rich beyond measure."),
        AllahName(89, "ٱلْمُغْنِي", "Al-Mughni", "The Enricher", "Enriches hearts with contentment and provision."),
        AllahName(90, "ٱلْمَانِعُ", "Al-Mani'", "The Preventer", "Shields His servants from unseen harm."),
        AllahName(91, "ٱلضَّارُّ", "Ad-Darr", "The Distresser", "Permits tests that awaken and purify souls."),
        AllahName(92, "ٱلنَّافِعُ", "An-Nafi'", "The Propitious", "The true source of every benefit and blessing."),
        AllahName(93, "ٱلنُّورُ", "An-Nur", "The Light", "Illuminates the heavens, earth, and believing hearts."),
        AllahName(94, "ٱلْهَادِي", "Al-Hadi", "The Guide", "Leads sincere seekers onto the straight path."),
        AllahName(95, "ٱلْبَدِيعُ", "Al-Badi'", "The Incomparable Originator", "Creates wonders without any prior model."),
        AllahName(96, "ٱلْبَاقِي", "Al-Baqi", "The Everlasting", "Eternal and enduring forever."),
        AllahName(97, "ٱلْوَارِثُ", "Al-Warith", "The Inheritor", "Remains sole Owner when all else ceases."),
        AllahName(98, "ٱلرَّشِيدُ", "Ar-Rashid", "The Guide to the Right Path", "Directs affairs with unerring rectitude."),
        AllahName(99, "ٱلصَّبُورُ", "As-Sabur", "The Patient", "Supremely patient, giving grace upon grace.")
    )

    val duroods: List<DuroodEntry> = listOf(
        DuroodEntry(
            id = "ibrahimi",
            title = "Durood Ibrahimi",
            arabic = "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ كَمَا صَلَّيْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ إِنَّكَ حَمِيدٌ مَجِيدٌ ۞ اللَّهُمَّ بَارِكْ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ كَمَا بَارَكْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ إِنَّكَ حَمِيدٌ مَجِيدٌ",
            transliteration = "Allahumma salli 'ala Muhammadin wa 'ala ali Muhammadin kama sallayta 'ala Ibrahima wa 'ala ali Ibrahima innaka Hamidun Majid. Allahumma barik 'ala Muhammadin wa 'ala ali Muhammadin kama barakta 'ala Ibrahima wa 'ala ali Ibrahima innaka Hamidun Majid.",
            english = "O Allah, send peace and blessings upon Muhammad and the family of Muhammad, as You sent peace upon Ibrahim and the family of Ibrahim; indeed You are Praiseworthy, Glorious. O Allah, bless Muhammad and the family of Muhammad, as You blessed Ibrahim and the family of Ibrahim; indeed You are Praiseworthy, Glorious.",
            urdu = "اے اللہ! رحمت نازل فرما محمد ﷺ پر اور آلِ محمد پر جس طرح تو نے رحمت نازل فرمائی ابراہیمؑ پر اور آلِ ابراہیم پر، بے شک تو قابلِ تعریف اور بڑی بزرگی والا ہے۔ اے اللہ! برکت نازل فرما محمد ﷺ پر اور آلِ محمد پر جس طرح تو نے برکت نازل فرمائی ابراہیمؑ پر اور آلِ ابراہیم پر، بے شک تو قابلِ تعریف اور بڑی بزرگی والا ہے۔",
            virtue = "The most authentic salawat taught directly by the Prophet ﷺ (Sahih al-Bukhari)."
        ),
        DuroodEntry(
            id = "short_salawat",
            title = "Short Salawat",
            arabic = "صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ",
            transliteration = "Sallallahu 'alayhi wa sallam",
            english = "May Allah send peace and blessings upon him.",
            urdu = "اللہ تعالیٰ آپ ﷺ پر رحمت اور سلامتی نازل فرمائے۔",
            virtue = "Whoever sends one blessing upon me, Allah sends ten blessings upon him (Sahih Muslim)."
        ),
        DuroodEntry(
            id = "tunajjina",
            title = "Durood Tunajjina",
            arabic = "اللَّهُمَّ صَلِّ عَلَى سَيِّدِنَا مُحَمَّدٍ صَلَاةً تُنْجِينَا بِهَا مِنْ جَمِيعِ الْأَهْوَالِ وَالْآفَاتِ وَتَقْضِي لَنَا بِهَا جَمِيعَ الْحَاجَاتِ وَتُطَهِّرُنَا بِهَا مِنْ جَمِيعِ السَّيِّئَاتِ وَتَرْفَعُنَا بِهَا عِنْدَكَ أَعْلَى الدَّرَجَاتِ وَتُبَلِّغُنَا بِهَا أَقْصَى الْغَايَاتِ مِنْ جَمِيعِ الْخَيْرَاتِ فِي الْحَيَاةِ وَبَعْدَ الْمَمَاتِ",
            transliteration = "Allahumma salli 'ala Sayyidina Muhammadin salatan tunjina biha min jami'il ahwali wal-afat, wa taqdi lana biha jami'al hajat, wa tutahhiruna biha min jami'is sayyi'at, wa tarfa'una biha 'indaka a'lad-darajat, wa tuballighuna biha aqsal-ghayat min jami'il khayrati fil-hayati wa ba'dal-mamat.",
            english = "O Allah, send blessings upon our master Muhammad through which You deliver us from all fears and calamities, fulfill all our needs, purify us from all sins, raise us to the highest stations before You, and help us reach the utmost goals of goodness in life and after death.",
            urdu = "اے اللہ! ہمارے سردار محمد ﷺ پر ایسا درود نازل فرما جس کے ذریعے تو ہمیں تمام خوف اور آفتوں سے نجات دے، ہماری تمام حاجتیں پوری فرمائے، ہمیں تمام گناہوں سے پاک کرے، اپنے نزدیک بلند درجات عطا فرمائے اور زندگی و موت کے بعد ہر بھلائی کی انتہا تک پہنچائے۔",
            virtue = "Widely recited for relief in times of hardship and heartfelt supplication."
        ),
        DuroodEntry(
            id = "taj",
            title = "Durood-e-Taj (Opening)",
            arabic = "اللَّهُمَّ صَلِّ عَلَى سَيِّدِنَا وَمَوْلَانَا مُحَمَّدٍ صَاحِبِ التَّاجِ وَالْمِعْرَاجِ وَالْبُرَاقِ وَالْعَلَمِ، دَافِعِ الْبَلَاءِ وَالْوَبَاءِ وَالْقَحْطِ وَالْمَرَضِ وَالْأَلَمِ",
            transliteration = "Allahumma salli 'ala Sayyidina wa Mawlana Muhammadin sahibil-taji wal-mi'raji wal-buraqi wal-'alam, dafi'il-bala'i wal-waba'i wal-qahti wal-maradi wal-alam.",
            english = "O Allah, send blessings upon our leader and master Muhammad, bearer of the crown, the ascension, the Buraq, and the banner; remover of hardship, plague, drought, illness, and pain.",
            urdu = "اے اللہ! ہمارے سردار و آقا محمد ﷺ پر درود بھیج جو تاج، معراج، براق اور علم والے ہیں، جو بلا، وبا، قحط، بیماری اور درد کو دور فرمانے والے ہیں۔",
            virtue = "Beloved devotional salawat praising the honor and Mi'raj of the Prophet ﷺ."
        ),
        DuroodEntry(
            id = "shifa",
            title = "Salawat of Healing (Shifa)",
            arabic = "اللَّهُمَّ صَلِّ عَلَى سَيِّدِنَا مُحَمَّدٍ طِبِّ الْقُلُوبِ وَدَوَائِهَا، وَعَافِيَةِ الْأَبْدَانِ وَشِفَائِهَا، وَنُورِ الْأَبْصَارِ وَضِيَائِهَا، وَعَلَى آلِهِ وَصَحْبِهِ وَسَلِّمْ",
            transliteration = "Allahumma salli 'ala Sayyidina Muhammadin tibbil-qulubi wa dawa'iha, wa 'afiyatil-abdani wa shifa'iha, wa nuril-absari wa diya'iha, wa 'ala alihi wa sahbihi wa sallim.",
            english = "O Allah, send blessings and peace upon our master Muhammad, the medicine and cure of hearts, the wellbeing and healing of bodies, and the light and radiance of eyes, and upon his family and companions.",
            urdu = "اے اللہ! ہمارے سردار محمد ﷺ پر درود و سلام بھیج جو دلوں کے طبیب اور دوا ہیں، جسموں کی عافیت اور شفا ہیں، اور آنکھوں کا نور اور روشنی ہیں، اور آپ کی آل اور صحابہ پر بھی۔",
            virtue = "Recited tenderly for spiritual serenity and healing of body and heart."
        ),
        DuroodEntry(
            id = "friday_salawat",
            title = "Durood for Friday (Salat al-Ummi)",
            arabic = "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ النَّبِيِّ الْأُمِّيِّ وَعَلَى آلِهِ وَسَلِّمْ تَسْلِيمًا",
            transliteration = "Allahumma salli 'ala Muhammadin an-Nabiyyil Ummiyyi wa 'ala alihi wa sallim taslima.",
            english = "O Allah, send blessings upon Muhammad, the unlettered Prophet, and upon his family, and grant them abundant peace.",
            urdu = "اے اللہ! محمد ﷺ جو نبی اُمی ہیں، ان پر اور ان کی آل پر خوب درود و سلام نازل فرما۔",
            virtue = "Recommended especially on Friday evenings and throughout Jumu'ah."
        )
    )

    val tasbihPresets: List<TasbihPreset> = listOf(
        TasbihPreset("subhanallah", "سُبْحَانَ اللَّهِ", "SubhanAllah", "Glory be to Allah", 33),
        TasbihPreset("alhamdulillah", "الْحَمْدُ لِلَّهِ", "Alhamdulillah", "All praise is for Allah", 33),
        TasbihPreset("allahuakbar", "اللَّهُ أَكْبَرُ", "Allahu Akbar", "Allah is the Greatest", 34),
        TasbihPreset("istighfar", "أَسْتَغْفِرُ اللَّهَ", "Astaghfirullah", "I seek forgiveness from Allah", 100),
        TasbihPreset("tahlil", "لَا إِلَٰهَ إِلَّا اللَّهُ", "La ilaha illallah", "There is no god worthy of worship except Allah", 100),
        TasbihPreset("subhanallah_wabihamdihi", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", "SubhanAllahi wa bihamdihi", "Glory and praise be to Allah", 100),
        TasbihPreset("hawqala", "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ", "La hawla wa la quwwata illa billah", "There is no power nor strength except through Allah", 33),
        TasbihPreset("salawat", "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ", "Allahumma salli 'ala Muhammad", "O Allah, send blessings upon Muhammad ﷺ", 100)
    )

    val sehriDua = FastingDua(
        title = "Sehri / Suhoor Intention",
        arabic = "وَبِصَوْمِ غَدٍ نَوَيْتُ مِنْ شَهْرِ رَمَضَانَ",
        transliteration = "Wa bisawmi ghadin nawaytu min shahri Ramadan",
        english = "I intend to keep the fast for tomorrow in the month of Ramadan.",
        urdu = "اور میں نے ماہِ رمضان کے کل کے روزے کی نیت کی۔"
    )

    val iftarDua = FastingDua(
        title = "Iftar Dua",
        arabic = "اللَّهُمَّ إِنِّي لَكَ صُمْتُ وَبِكَ آمَنْتُ وَعَلَيْكَ تَوَكَّلْتُ وَعَلَى رِزْقِكَ أَفْطَرْتُ",
        transliteration = "Allahumma inni laka sumtu, wa bika amantu, wa 'alayka tawakkaltu, wa 'ala rizqika aftartu",
        english = "O Allah, I fasted for You, I believe in You, I put my trust in You, and I break my fast with Your sustenance.",
        urdu = "اے اللہ! میں نے تیرے لیے روزہ رکھا، تجھ پر ایمان لایا، تجھ پر بھروسہ کیا اور تیرے رزق سے افطار کیا۔"
    )

    val iftarSunnahDua = FastingDua(
        title = "Sunnah Dua Upon Breaking Fast",
        arabic = "ذَهَبَ الظَّمَأُ وَابْتَلَّتِ الْعُرُوقُ وَثَبَتَ الْأَجْرُ إِنْ شَاءَ اللَّهُ",
        transliteration = "Dhahabadh-dhama'u wabtallatil-'uruqu wa thabatal-ajru in sha Allah",
        english = "The thirst is gone, the veins are moistened, and the reward is assured, if Allah wills.",
        urdu = "پیاس جاتی رہی، رگیں تر ہو گئیں اور ان شاء اللہ اجر ثابت ہو گیا۔"
    )

    val wallpapers: List<WallpaperItem> = listOf(
        WallpaperItem(
            id = "golden_arch",
            title = "Golden Archway",
            subtitle = "Morning sunrise serenity",
            drawableRes = R.drawable.img_wallpaper_golden_arch
        ),
        WallpaperItem(
            id = "emerald_gold",
            title = "Emerald Arabesque",
            subtitle = "Velvet jade & matte gold",
            drawableRes = R.drawable.img_wallpaper_emerald_gold
        ),
        WallpaperItem(
            id = "desert_crescent",
            title = "Desert Crescent",
            subtitle = "Twilight dunes & moon",
            drawableRes = R.drawable.img_wallpaper_desert_crescent
        ),
        WallpaperItem(
            id = "lantern_calm",
            title = "Quiet Lantern",
            subtitle = "Warm brass on marble",
            drawableRes = R.drawable.img_wallpaper_lantern_calm
        )
    )

    val ringtones: List<RingtoneItem> = listOf(
        RingtoneItem("fajr_dawn", "Fajr Dawn Chime", "Alarm / Ringtone", "0:05", R.raw.tone_fajr_dawn),
        RingtoneItem("medina_chime", "Medina Soft Bell", "Notification", "0:04", R.raw.tone_medina_chime),
        RingtoneItem("hijaz_oud", "Hijaz Gentle Phrase", "Ringtone", "0:05", R.raw.tone_hijaz_oud),
        RingtoneItem("tasbih_bell", "Tasbih Crystal Tone", "Notification", "0:03", R.raw.tone_tasbih_bell),
        RingtoneItem("serenity_echo", "Serenity Echo", "Calm Alert", "0:05", R.raw.tone_serenity_echo)
    )

    private val eventDefs = listOf(
        IslamicEventDef("Islamic New Year", 1, 1, "First day of Muharram marking the Hijri migration."),
        IslamicEventDef("Day of Ashura", 1, 10, "Recommended day of fasting and gratitude."),
        IslamicEventDef("Mawlid an-Nabi", 3, 12, "Remembering the life and mercy of Prophet Muhammad ﷺ."),
        IslamicEventDef("Isra and Mi'raj", 7, 27, "The Night Journey and Ascension."),
        IslamicEventDef("Mid-Sha'ban", 8, 15, "Night of seeking forgiveness and renewal."),
        IslamicEventDef("Start of Ramadan", 9, 1, "Beginning of the blessed month of fasting and Quran."),
        IslamicEventDef("Laylatul Qadr", 9, 27, "Night of Power, better than a thousand months."),
        IslamicEventDef("Eid al-Fitr", 10, 1, "Festival of gratitude celebrating completion of Ramadan."),
        IslamicEventDef("Day of Arafah", 12, 9, "Pinnacle of Hajj and recommended day of fasting."),
        IslamicEventDef("Eid al-Adha", 12, 10, "Festival of Sacrifice commemorating devotion.")
    )

    private val hijriMonthNames = arrayOf(
        "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
        "Jumada al-Ula", "Jumada al-Thani", "Rajab", "Sha'ban",
        "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
    )

    fun hijriMonthName(month: Int): String = hijriMonthNames[(month - 1).coerceIn(0, 11)]

    fun computeUpcomingEvents(today: LocalDate = LocalDate.now()): List<UpcomingIslamicEvent> {
        val hijriToday = HijrahDate.from(today)
        val currentHijriYear = hijriToday.get(ChronoField.YEAR)
        return eventDefs.mapNotNull { def ->
            runCatching {
                var candidateHijri = HijrahDate.of(currentHijriYear, def.hijriMonth, def.hijriDay)
                var greg = LocalDate.from(candidateHijri)
                if (greg.isBefore(today)) {
                    candidateHijri = HijrahDate.of(currentHijriYear + 1, def.hijriMonth, def.hijriDay)
                    greg = LocalDate.from(candidateHijri)
                }
                val days = ChronoUnit.DAYS.between(today, greg).coerceAtLeast(0L)
                val year = candidateHijri.get(ChronoField.YEAR)
                UpcomingIslamicEvent(
                    title = def.title,
                    hijriLabel = "${def.hijriDay} ${hijriMonthName(def.hijriMonth)} $year AH",
                    gregorianDate = greg,
                    daysAway = days,
                    description = def.description
                )
            }.getOrNull()
        }.sortedBy { it.daysAway }
    }
}
