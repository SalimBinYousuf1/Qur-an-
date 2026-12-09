package com.example

import android.view.Surface
import com.example.data.download.DownloadRepository
import com.example.data.download.Sha256Verifier
import com.example.data.quran.CityEntity
import com.example.data.quran.HdPageManager
import com.example.data.quran.QuranRepository
import com.example.data.quran.SurahEntity
import com.example.domain.usecase.ArabicDiacriticsHelper
import com.example.domain.usecase.ArabicNormalizer
import com.example.domain.usecase.AsrMethod
import com.example.domain.usecase.CalculationMethod
import com.example.domain.usecase.HijriDateFormatter
import com.example.domain.usecase.PrayerName
import com.example.domain.usecase.PrayerTimesCalculator
import com.example.domain.usecase.QiblaCalculator
import com.example.domain.usecase.QuranSearchEngine
import com.example.domain.usecase.SuggestionKind
import com.example.domain.usecase.VerseOfTheDay
import com.example.data.hadith.HadithRepository
import com.example.data.prefs.ArabicScript
import com.example.data.prefs.UnifiedTheme
import com.example.data.prefs.UserSettings
import com.example.feature.reader.PageDialMath
import com.example.sensors.CompassMath
import com.example.ui.theme.ClassicDarkExtendedColors
import com.example.ui.theme.ClassicLightExtendedColors
import com.example.ui.theme.RainGlassExtendedColors
import com.example.ui.theme.nextUnifiedThemeOnSwipeLeft
import com.example.ui.theme.prevUnifiedThemeOnSwipeRight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class QuranLogicUnitTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `arabic normalizer strips harakat and unifies letters`() {
        val raw = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
        val normalized = ArabicNormalizer.normalize(raw)
        assertEquals("بسم الله الرحمن الرحيم", normalized)

        val variants = "أَإِآٱ ـ مُوسَىٰ رَحْمَةً"
        assertEquals("اااا موسي رحمه", ArabicNormalizer.normalize(variants))
    }

    @Test
    fun `arabic indic digits format numbers accurately`() {
        assertEquals("٢٨٦", ArabicNormalizer.toArabicIndic(286))
        assertEquals("٢:٢٥٥", ArabicNormalizer.toArabicIndic("2:255"))
    }

    @Test
    fun `qibla calculator computes accurate bearings and proximity`() {
        val srinagar = QiblaCalculator.calculate(34.0837, 74.7973)
        assertTrue("Expected WSW bearing ~256, was ${srinagar.bearingDegrees}", srinagar.bearingDegrees in 252..260)
        assertEquals("WSW", srinagar.compassDirection)
        assertFalse(srinagar.isAtKaaba)

        val london = QiblaCalculator.calculate(51.5074, -0.1278)
        assertTrue("Expected ESE bearing ~119, was ${london.bearingDegrees}", london.bearingDegrees in 115..123)
        assertEquals("ESE", london.compassDirection)

        val newYork = QiblaCalculator.calculate(40.7128, -74.0060)
        assertTrue("Expected ENE bearing ~58, was ${newYork.bearingDegrees}", newYork.bearingDegrees in 55..62)
        assertEquals("ENE", newYork.compassDirection)

        val makkah = QiblaCalculator.calculate(QiblaCalculator.KAABA_LAT, QiblaCalculator.KAABA_LON)
        assertTrue(makkah.isAtKaaba)
        assertTrue(makkah.distanceKm <= 0.1)
    }

    @Test
    fun `prayer times follow chronological order and hanafi asr is later`() {
        val date = LocalDate.of(2026, 5, 15)
        val standard = PrayerTimesCalculator.calculate(
            date = date,
            latitude = 34.0837,
            longitude = 74.7973,
            timezoneId = "Asia/Kolkata",
            method = CalculationMethod.KARACHI,
            asrMethod = AsrMethod.STANDARD
        )
        val hanafi = PrayerTimesCalculator.calculate(
            date = date,
            latitude = 34.0837,
            longitude = 74.7973,
            timezoneId = "Asia/Kolkata",
            method = CalculationMethod.KARACHI,
            asrMethod = AsrMethod.HANAFI
        )

        assertFalse(standard.isHighLatitudeAdjusted)
        assertTrue(standard.fajr.isBefore(standard.sunrise))
        assertTrue(standard.sunrise.isBefore(standard.dhuhr))
        assertTrue(standard.dhuhr.isBefore(standard.asr))
        assertTrue(standard.asr.isBefore(standard.maghrib))
        assertTrue(standard.maghrib.isBefore(standard.isha))
        assertTrue("Hanafi Asr should be after Standard Asr", hanafi.asr.isAfter(standard.asr))

        assertEquals(PrayerName.FAJR, PrayerTimesCalculator.currentOrNextPrayer(standard, LocalTime.of(3, 0)))
        assertEquals(PrayerName.DHUHR, PrayerTimesCalculator.currentOrNextPrayer(standard, standard.fajr.plusMinutes(10)))
        assertEquals(PrayerName.ISHA, PrayerTimesCalculator.currentOrNextPrayer(standard, standard.maghrib.plusMinutes(5)))
    }

    @Test
    fun `high latitude summer solstice triggers fallback adjustment`() {
        val osloSummer = PrayerTimesCalculator.calculate(
            date = LocalDate.of(2026, 6, 21),
            latitude = 59.9139,
            longitude = 10.7522,
            timezoneId = "Europe/Oslo",
            method = CalculationMethod.MWL,
            asrMethod = AsrMethod.STANDARD
        )
        assertTrue(osloSummer.isHighLatitudeAdjusted)
    }

    @Test
    fun `hijri date formatter and verse of day return valid outputs`() {
        val date = LocalDate.of(2026, 5, 15)
        val en = HijriDateFormatter.format(date, isArabic = false)
        val ar = HijriDateFormatter.format(date, isArabic = true)
        assertTrue(en.isNotBlank())
        assertTrue(ar.isNotBlank())

        val idx1 = VerseOfTheDay.globalIndexForDate(LocalDate.of(2026, 1, 1))
        val idxLast = VerseOfTheDay.globalIndexForDate(LocalDate.of(2026, 12, 31))
        assertEquals(1, idx1)
        assertTrue(idxLast in 1..6236)
    }

    @Test
    fun `sha256 verifier detects valid and corrupted files`() {
        val file = tempFolder.newFile("sample.txt")
        file.writeText("Alhamdulillah")
        val digest = Sha256Verifier.sha256(file)
        assertEquals(64, digest.length)
        assertTrue(Sha256Verifier.verify(file, digest.uppercase()))
        assertFalse(Sha256Verifier.verify(file, "0".repeat(64)))

        val missing = tempFolder.newFile("deleted.txt").apply { delete() }
        assertFalse(Sha256Verifier.verify(missing, digest))
    }

    @Test
    fun `silk arabic diacritics preserve dagger alif and obey all four rules`() {
        // Rule 1 & 2: Keep U+0670 (dagger alif) intact; remove redundant U+064E on the same cluster
        val withRedundantFatha = "مَ\u0670لِكِ ٱلرَّحْمَ\u0670نِ"
        val formatted = ArabicDiacriticsHelper.formatSilkDisplay(withRedundantFatha)
        assertTrue("Dagger alif must be preserved", formatted.contains('\u0670'))
        assertEquals("م\u0670لِكِ ٱلرَّحْم\u0670نِ", formatted)

        // Rule 2 & 3: Add fatha only where word needs one and no dagger alif is present
        val unmarked = "الرحم\u0670ن"
        val fixed = ArabicDiacriticsHelper.correctSilkDiacritics(unmarked)
        // Cluster 2 ('ر') gets fatha, cluster 4 ('م') has U+0670 so NO fatha added
        assertEquals("الرَّحْم\u0670ن".replace("َّْ", "") // verify exact positions below
            .let { "ال" + "ر\u064E" + "ح" + "م\u0670" + "ن" }, fixed)

        // Rule 4: Do not alter shadda, kasra, damma, or sukun
        val preservesMarks = "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ"
        assertEquals(preservesMarks, ArabicDiacriticsHelper.formatSilkDisplay(preservesMarks))
    }

    @Test
    fun `compass math handles 360 degree wraparound smoothly`() {
        val smoothed = CompassMath.circularSmoothAngle(prevDeg = 358f, rawDeg = 2f, alpha = 0.5f)
        assertTrue("Expected wraparound near 0/360, was $smoothed", smoothed >= 359.5f || smoothed <= 0.5f)

        val unwrappedRight = CompassMath.unwrapRotation(prevUnwrappedDeg = 355f, targetNormalizedDeg = 5f)
        assertEquals(365f, unwrappedRight, 0.01f)

        val unwrappedLeft = CompassMath.unwrapRotation(prevUnwrappedDeg = 5f, targetNormalizedDeg = 355f)
        assertEquals(-5f, unwrappedLeft, 0.01f)

        // Adaptive filter reacts faster to large turns than tiny jitter
        val fastTurn = CompassMath.adaptiveSmoothAngle(prevDeg = 0f, rawDeg = 90f)
        val tinyJitter = CompassMath.adaptiveSmoothAngle(prevDeg = 0f, rawDeg = 0.5f)
        assertTrue("Expected rapid turn tracking (>40 deg), was $fastTurn", fastTurn > 40f)
        assertTrue("Expected jitter damping (<0.2 deg), was $tinyJitter", tinyJitter < 0.2f)

        assertEquals("N", CompassMath.cardinal16(0f))
        assertEquals("WSW", CompassMath.cardinal16(256f))
        assertEquals("N", CompassMath.cardinal16(359f))
    }

    @Test
    fun `download repository strips tafsir html cleanly`() {
        val html = "<h2>Commentary</h2><p>In the name of &quot;Allah&quot; &amp; His mercy.<br/>Line two.</p>"
        val clean = DownloadRepository.stripHtmlCleanly(html)
        assertEquals("Commentary\n\nIn the name of \"Allah\" & His mercy.\nLine two.", clean)
    }

    @Test
    fun `compass 3d azimuth stays accurate across flat tilted upright rotations and declination`() {
        fun buildRotationMatrix(azimuthDeg: Float, pitchDeg: Float, rollDeg: Float = 0f): FloatArray {
            val az = Math.toRadians(azimuthDeg.toDouble())
            val p = Math.toRadians(pitchDeg.toDouble())
            val r = Math.toRadians(rollDeg.toDouble())
            val cz = cos(-az); val sz = sin(-az)
            val cx = cos(p); val sx = sin(p)
            val cy = cos(r); val sy = sin(r)
            // Compute R = Rz(-az) * Rx(pitch) * Ry(roll)
            val r00 = cz * cy - sz * sx * sy
            val r01 = -sz * cx
            val r02 = cz * sy + sz * sx * cy
            val r10 = sz * cy + cz * sx * sy
            val r11 = cz * cx
            val r12 = sz * sy - cz * sx * cy
            val r20 = -cx * sy
            val r21 = sx
            val r22 = cx * cy
            return floatArrayOf(
                r00.toFloat(), r01.toFloat(), r02.toFloat(),
                r10.toFloat(), r11.toFloat(), r12.toFloat(),
                r20.toFloat(), r21.toFloat(), r22.toFloat()
            )
        }

        val testAzimuths = listOf(0f, 45f, 90f, 137f, 180f, 256f, 315f)
        val testPitches = listOf(0f, 35f, 45f, 60f, 89f)
        for (az in testAzimuths) {
            for (pitch in testPitches) {
                val rolls = if (pitch >= 80f) listOf(0f) else listOf(-40f, 0f, 35f, 50f)
                for (roll in rolls) {
                    val res = CompassMath.computeAzimuthDegrees(
                        rotationMatrix = buildRotationMatrix(az, pitch, roll),
                        displayRotation = Surface.ROTATION_0,
                        declinationDeg = 0f
                    )
                    assertNotNull(res)
                    val diff = abs(CompassMath.shortestAngleDiff(res!!.first, az))
                    assertTrue("Azimuth $az at pitch $pitch roll $roll gave ${res.first} (diff $diff)", diff < 0.5f)
                }
            }
        }

        // Upright detection respects screenUpZ < 0.35 threshold
        assertFalse(CompassMath.computeAzimuthDegrees(buildRotationMatrix(90f, 35f), Surface.ROTATION_0, 0f)!!.second)
        assertTrue(CompassMath.computeAzimuthDegrees(buildRotationMatrix(90f, 85f), Surface.ROTATION_0, 0f)!!.second)

        // Landscape rotation 90 shifts top of screen clockwise by 90 deg relative to natural Y axis
        val flat215 = buildRotationMatrix(215f, 20f)
        val rot90 = CompassMath.computeAzimuthDegrees(flat215, Surface.ROTATION_90, 0f)!!
        assertTrue(abs(CompassMath.shortestAngleDiff(rot90.first, 305f)) < 0.5f)

        // Eastward magnetic declination adds cleanly to magnetic azimuth
        val withDecl = CompassMath.computeAzimuthDegrees(buildRotationMatrix(100f, 30f), Surface.ROTATION_0, 4.5f)!!
        assertTrue(abs(CompassMath.shortestAngleDiff(withDecl.first, 104.5f)) < 0.5f)
    }

    @Test
    fun `offline nearest city lookup and tafsir snippet extraction work accurately`() {
        val cities = listOf(
            CityEntity(1, "Makkah", "Makkah", "SA", 21.3891, 39.8579, "Asia/Riyadh", 1600000),
            CityEntity(2, "London", "London", "GB", 51.5074, -0.1278, "Europe/London", 9000000),
            CityEntity(3, "Srinagar", "Srinagar", "IN", 34.0837, 74.7973, "Asia/Kolkata", 1200000)
        )
        val nearJeddah = QuranRepository.findNearestCityFromList(21.5, 39.2, cities)
        assertEquals("Makkah", nearJeddah?.name)

        val nearOxford = QuranRepository.findNearestCityFromList(51.75, -1.25, cities)
        assertEquals("London", nearOxford?.name)

        val longText = "A".repeat(150) + " mercy and guidance for believers " + "B".repeat(150)
        val snippet = QuranRepository.extractSnippet(longText, "mercy", maxLen = 80)
        assertTrue(snippet.contains("mercy", ignoreCase = true))
        assertTrue(snippet.length <= 85)
    }

    @Test
    fun `quran com tafsir page url targets v4 by_chapter endpoint without stripping text field`() {
        val url = DownloadRepository.buildQuranComTafsirPageUrl(
            baseUrl = "https://api.quran.com/api/v4/tafsirs/169",
            surahId = 2,
            page = 3
        )
        assertEquals("https://api.quran.com/api/v4/tafsirs/169/by_chapter/2?per_page=50&page=3", url)
        assertFalse(url.contains("fields="))
        assertFalse(url.contains("/quran/tafsirs/"))
    }

    @Test
    fun `spa5k tafsir fallback url and html stripper work without android runtime`() {
        val url = DownloadRepository.buildSpa5kTafsirSurahUrl("en-tafisr-ibn-kathir", 2)
        assertEquals("https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@latest/tafsir/en-tafisr-ibn-kathir/2.json", url)
        val cleaned = DownloadRepository.stripHtmlCleanly("<p>In the name of <b>Allah</b></p><br/>Mercy &amp; Peace")
        assertEquals("In the name of Allah\n\nMercy & Peace", cleaned)
    }

    @Test
    fun `surah names outside mushaf receive full canonical harakat`() {
        val sampleBare = listOf("الفاتحة", "البقرة", "إبراهيم", "طه", "الرحمن", "الإخلاص", "الناس")
        val harakatMarks = setOf('\u064E', '\u064F', '\u0650', '\u0651', '\u0652', '\u0670')
        for (name in sampleBare) {
            val formatted = ArabicDiacriticsHelper.formatSilkDisplay(name)
            assertTrue(
                "Expected harakat on $name, got $formatted",
                formatted.any { it in harakatMarks }
            )
            assertEquals(ArabicNormalizer.normalize(name), ArabicNormalizer.normalize(formatted))
        }
    }

    @Test
    fun `page dial math enforces 5-number fade window and 1 to 604 bounds`() {
        assertEquals(1f, PageDialMath.tickAlpha(0f), 0.001f)
        assertEquals(1f, PageDialMath.tickAlpha(1.6f), 0.001f)
        assertEquals(0.5f, PageDialMath.tickAlpha(2.1f), 0.01f)
        assertEquals(0f, PageDialMath.tickAlpha(2.6f), 0.001f)
        assertEquals(0f, PageDialMath.tickAlpha(-3.0f), 0.001f)

        assertEquals(1, PageDialMath.stepBackward(1))
        assertEquals(9, PageDialMath.stepBackward(10))
        assertEquals(604, PageDialMath.stepForward(604))
        assertEquals(11, PageDialMath.stepForward(10))

        assertEquals(1, PageDialMath.snapTargetPage(-5f))
        assertEquals(604, PageDialMath.snapTargetPage(700f))
        assertEquals(302, PageDialMath.snapTargetPage(302.4f))
    }

    @Test
    fun `hd page manager builds width_1920 urls and validates png headers`() {
        assertEquals(
            "https://files.quran.app/hafs/madani/width_1920/page001.png",
            HdPageManager.hdPageUrl(1)
        )
        assertEquals(
            "https://files.quran.app/hafs/madani/width_1920/page604.png",
            HdPageManager.hdPageUrl(604)
        )
        val validPng = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00)
        val invalidHtml = "<html/>".encodeToByteArray()
        assertTrue(HdPageManager.hasPngMagicHeader(validPng))
        assertFalse(HdPageManager.hasPngMagicHeader(invalidHtml))
    }

    @Test
    fun `unified theme defaults to off white and swipes symmetrically left and right`() {
        val defaultSettings = UserSettings()
        assertEquals(UnifiedTheme.OFF_WHITE, defaultSettings.resolveUnifiedTheme())
        assertEquals(
            listOf(
                UnifiedTheme.OFF_WHITE,
                UnifiedTheme.SOFT_NEUMORPHIC,
                UnifiedTheme.RAIN_GLASS,
                UnifiedTheme.DARK
            ),
            UnifiedTheme.entries
        )

        // Swipe left cycles forward: OFF_WHITE -> SOFT_NEUMORPHIC -> RAIN_GLASS -> DARK -> OFF_WHITE
        assertEquals(UnifiedTheme.SOFT_NEUMORPHIC, nextUnifiedThemeOnSwipeLeft(UnifiedTheme.OFF_WHITE))
        assertEquals(UnifiedTheme.RAIN_GLASS, nextUnifiedThemeOnSwipeLeft(UnifiedTheme.SOFT_NEUMORPHIC))
        assertEquals(UnifiedTheme.DARK, nextUnifiedThemeOnSwipeLeft(UnifiedTheme.RAIN_GLASS))
        assertEquals(UnifiedTheme.OFF_WHITE, nextUnifiedThemeOnSwipeLeft(UnifiedTheme.DARK))

        // Swipe right cycles backward through exact same sequence
        assertEquals(UnifiedTheme.DARK, prevUnifiedThemeOnSwipeRight(UnifiedTheme.OFF_WHITE))
        assertEquals(UnifiedTheme.RAIN_GLASS, prevUnifiedThemeOnSwipeRight(UnifiedTheme.DARK))
        assertEquals(UnifiedTheme.SOFT_NEUMORPHIC, prevUnifiedThemeOnSwipeRight(UnifiedTheme.RAIN_GLASS))
        assertEquals(UnifiedTheme.OFF_WHITE, prevUnifiedThemeOnSwipeRight(UnifiedTheme.SOFT_NEUMORPHIC))
    }

    @Test
    fun `rain glass and classic popup palettes force 100 percent solid opaque surfaces`() {
        val popup = RainGlassExtendedColors.asPopup()
        assertTrue(popup.isPopup)
        assertTrue(popup.isRainGlass)
        assertTrue(popup.isDark)
        assertEquals(1f, popup.sheetSurface.alpha, 0.001f)
        assertEquals(1f, popup.surface.alpha, 0.001f)
        assertEquals(1f, popup.paper.alpha, 0.001f)
        assertEquals(1f, popup.primarySoft.alpha, 0.001f)
        assertEquals(1f, popup.chip.alpha, 0.001f)

        val classicLightPopup = ClassicLightExtendedColors.asPopup()
        assertTrue(classicLightPopup.isPopup)
        assertTrue(classicLightPopup.isClassic)
        assertFalse(classicLightPopup.isDark)
        assertEquals(1f, classicLightPopup.sheetSurface.alpha, 0.001f)
        assertEquals(1f, classicLightPopup.surface.alpha, 0.001f)
        assertEquals(1f, classicLightPopup.paper.alpha, 0.001f)
        assertEquals(1f, classicLightPopup.primarySoft.alpha, 0.001f)
        assertEquals(1f, classicLightPopup.chip.alpha, 0.001f)

        val classicDarkPopup = ClassicDarkExtendedColors.asPopup()
        assertTrue(classicDarkPopup.isPopup)
        assertTrue(classicDarkPopup.isClassic)
        assertTrue(classicDarkPopup.isDark)
        assertEquals(1f, classicDarkPopup.sheetSurface.alpha, 0.001f)
        assertEquals(1f, classicDarkPopup.surface.alpha, 0.001f)
        assertEquals(1f, classicDarkPopup.paper.alpha, 0.001f)
        assertEquals(1f, classicDarkPopup.primarySoft.alpha, 0.001f)
        assertEquals(1f, classicDarkPopup.chip.alpha, 0.001f)
    }

    @Test
    fun `smart search engine understands references, jumps, phonetic typos, famous verses, and topics`() {
        val sampleSurahs = listOf(
            SurahEntity(1, "الفاتحة", "The Opening", "Al-Fatiha", 7, "Meccan", 1, 1),
            SurahEntity(2, "البقرة", "The Cow", "Al-Baqarah", 286, "Medinan", 2, 1),
            SurahEntity(18, "الكهف", "The Cave", "Al-Kahf", 110, "Meccan", 293, 15),
            SurahEntity(36, "يس", "Ya-Sin", "Ya-Sin", 83, "Meccan", 440, 22),
            SurahEntity(55, "الرحمن", "The Most Merciful", "Ar-Rahman", 78, "Medinan", 531, 27),
            SurahEntity(112, "الإخلاص", "Sincerity", "Al-Ikhlas", 4, "Meccan", 604, 30)
        )

        // Direct verse reference with Western and Arabic-Indic numerals
        assertEquals(2 to 255, QuranSearchEngine.analyze("2:255", sampleSurahs).reference)
        assertEquals(2 to 255, QuranSearchEngine.analyze("٢:٢٥٥", sampleSurahs).reference)
        assertEquals(55 to 13, QuranSearchEngine.analyze("rehman 13", sampleSurahs).reference)
        assertEquals(18 to 10, QuranSearchEngine.analyze("kahaf 10", sampleSurahs).reference)

        // Page & Juz jumps
        assertEquals(42, QuranSearchEngine.analyze("page 42", sampleSurahs).pageJump)
        assertEquals(15, QuranSearchEngine.analyze("safha 15", sampleSurahs).pageJump)
        assertEquals(30, QuranSearchEngine.analyze("Juz Amma", sampleSurahs).juzJump)
        assertEquals(18, QuranSearchEngine.analyze("para 18", sampleSurahs).juzJump)

        // Fuzzy & phonetic Surah matching
        val fatihaTypo = QuranSearchEngine.analyze("fatiah", sampleSurahs)
        assertEquals(1, fatihaTypo.surahMatches.firstOrNull()?.surah?.id)
        val yaseenPhonetic = QuranSearchEngine.analyze("yaseen", sampleSurahs)
        assertEquals(36, yaseenPhonetic.surahMatches.firstOrNull()?.surah?.id)
        val ekhlasFuzzy = QuranSearchEngine.analyze("ekhlas", sampleSurahs)
        assertEquals(112, ekhlasFuzzy.surahMatches.firstOrNull()?.surah?.id)

        // Famous verses & suggestions
        val kursi = QuranSearchEngine.analyze("ayatul kursi", sampleSurahs)
        assertTrue(kursi.curatedVerses.any { it.surahId == 2 && it.ayahNumber == 255 })
        assertTrue(kursi.suggestions.any { it.kind == SuggestionKind.FAMOUS_VERSE && it.directSurahId == 2 && it.directAyahNumber == 255 })

        val kun = QuranSearchEngine.analyze("kun fayakun", sampleSurahs)
        assertTrue(kun.curatedVerses.any { it.surahId == 36 && it.ayahNumber == 82 })

        // Topical / phonetic expansion for Sabr & Prophet Musa
        val sabr = QuranSearchEngine.analyze("sabr", sampleSurahs)
        assertTrue(sabr.translationSynonyms.contains("patience"))
        assertTrue(sabr.arabicFallbackTerms.isNotEmpty())

        val musa = QuranSearchEngine.analyze("moosa", sampleSurahs)
        assertTrue(musa.translationSynonyms.contains("Moses"))
        assertTrue(musa.arabicFallbackTerms.contains("موسي"))
    }

    @Test
    fun `arabic script defaults to indopak and converts accurately across all three scripts`() {
        val defaultSettings = UserSettings()
        assertEquals(ArabicScript.INDOPAK, defaultSettings.arabicScript)
        assertEquals(listOf("indopak", "imlaei", "uthmani"), ArabicScript.entries.map { it.id })
        assertEquals(ArabicScript.IMLAEI, ArabicScript.valueOf("IMLAEI"))
        assertEquals(ArabicScript.UTHMANI, ArabicScript.valueOf("UTHMANI"))

        val uthmaniSample = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ"
        val indoPak = ArabicDiacriticsHelper.toIndoPakScript(uthmaniSample)
        assertFalse("Indo-Pak should replace Alif Wasla", indoPak.contains('\u0671'))
        assertTrue("Indo-Pak should use classic jazm U+06E1", indoPak.contains('\u06E1'))
        assertTrue("Indo-Pak should preserve standing zabar U+0670", indoPak.contains('\u0670'))

        val imlaei = ArabicDiacriticsHelper.toImlaeiScript(uthmaniSample)
        assertFalse("Imla'i should replace Alif Wasla", imlaei.contains('\u0671'))
        assertFalse("Imla'i should not contain Indo-Pak jazm", imlaei.contains('\u06E1'))
        assertTrue("Imla'i should keep standard sukun", imlaei.contains('\u0652'))

        val bismillahIndo = ArabicDiacriticsHelper.bismillahForScript(ArabicScript.INDOPAK)
        val bismillahIml = ArabicDiacriticsHelper.bismillahForScript(ArabicScript.IMLAEI)
        val bismillahUth = ArabicDiacriticsHelper.bismillahForScript(ArabicScript.UTHMANI)
        assertTrue(bismillahIndo.contains('\u06E1'))
        assertTrue(bismillahIml.contains('\u0652'))
        assertTrue(bismillahUth.contains('\u0671'))
    }

    @Test
    fun `twelve hour reflection indices rotate every 12h and stay in bounds`() {
        val bucket0 = VerseOfTheDay.bucketFor12Hours(0L)
        val bucket1 = VerseOfTheDay.bucketFor12Hours(VerseOfTheDay.TWELVE_HOURS_MILLIS)
        assertEquals(0L, bucket0)
        assertEquals(1L, bucket1)

        val seenAyahs = (0L..20L).map { VerseOfTheDay.ayahIndexFor12HourBucket(it) }
        assertTrue(seenAyahs.all { it in 1..6236 })
        assertEquals(seenAyahs.size, seenAyahs.toSet().size)

        val hIdx0 = VerseOfTheDay.hadithIndexFor12HourBucket(bucket0, poolSize = 20)
        val hIdx1 = VerseOfTheDay.hadithIndexFor12HourBucket(bucket1, poolSize = 20)
        assertTrue(hIdx0 in 0 until 20)
        assertTrue(hIdx1 in 0 until 20)
        assertTrue(hIdx0 != hIdx1)
    }

    @Test
    fun `hd page manager maps all three scripts and hadith urls include fallback slugs`() {
        assertEquals("hd_mushaf_indopak", HdPageManager.packIdForScript(ArabicScript.INDOPAK))
        assertEquals("hd_mushaf_imlaei", HdPageManager.packIdForScript(ArabicScript.IMLAEI))
        assertEquals("hd_mushaf_pages", HdPageManager.packIdForScript(ArabicScript.UTHMANI))

        assertEquals(ArabicScript.INDOPAK, HdPageManager.scriptForPackId("hd_mushaf_indopak"))
        assertEquals(ArabicScript.IMLAEI, HdPageManager.scriptForPackId("hd_mushaf_imlaei"))
        assertEquals(ArabicScript.UTHMANI, HdPageManager.scriptForPackId("hd_mushaf_pages"))

        val nawawiUrls = HadithRepository.editionUrls("eng", "nawawi")
        assertTrue(nawawiUrls.any { it.endsWith("/eng-nawawi.min.json") })
        assertTrue(nawawiUrls.any { it.endsWith("/eng-nawawi40.min.json") })
    }
}
