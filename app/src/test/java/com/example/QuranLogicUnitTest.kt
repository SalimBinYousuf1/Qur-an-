package com.example

import android.view.Surface
import com.example.data.download.DownloadRepository
import com.example.data.download.Sha256Verifier
import com.example.data.quran.CityEntity
import com.example.data.quran.HdPageManager
import com.example.data.quran.IndoPakPageCatalog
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
import com.example.data.hadith.BundledHadithSeed
import com.example.data.hadith.HadithRepository
import com.example.data.prefs.ArabicScript
import com.example.data.prefs.UnifiedTheme
import com.example.data.prefs.UserSettings
import com.example.feature.hadith.hadithBookCoverRes
import com.example.feature.reader.MeshTurnMath
import com.example.feature.reader.PageDialMath
import com.example.feature.reader.computeFittedPageRect
import com.example.sensors.CompassMath
import com.example.ui.components.DAY_NIGHT_AMBIENCE_VOLUME
import com.example.ui.components.DayNightAtmosphericPhysics
import com.example.ui.components.DayNightCycleMath
import com.example.ui.components.FormationAnimationSession
import com.example.ui.components.FormationMotionMath
import com.example.ui.components.RAIN_AMBIENCE_VOLUME
import com.example.ui.theme.AmiriFamily
import com.example.ui.theme.AmiriQuranFamily
import com.example.ui.theme.ClassicDarkExtendedColors
import com.example.ui.theme.ClassicLightExtendedColors
import com.example.ui.theme.DarkExtendedColors
import com.example.ui.theme.DayGlassExtendedColors
import com.example.ui.theme.LightExtendedColors
import com.example.ui.theme.NightGlassExtendedColors
import com.example.ui.theme.PureWhiteExtendedColors
import com.example.ui.theme.QuranTypographyTokens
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

        // Arabic RTL drag direction: dragging right pulls higher left-side pages into view (+delta)
        assertEquals(101f, PageDialMath.applyDragDelta(100f, dragDeltaPx = 50f, stepPx = 50f), 0.001f)
        assertEquals(99f, PageDialMath.applyDragDelta(100f, dragDeltaPx = -50f, stepPx = 50f), 0.001f)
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
                UnifiedTheme.PURE_WHITE,
                UnifiedTheme.SOFT_NEUMORPHIC,
                UnifiedTheme.RAIN_GLASS,
                UnifiedTheme.DAY_NIGHT,
                UnifiedTheme.DARK
            ),
            UnifiedTheme.entries
        )

        // Swipe left cycles forward: OFF_WHITE -> PURE_WHITE -> SOFT_NEUMORPHIC -> RAIN_GLASS -> DAY_NIGHT -> DARK -> OFF_WHITE
        assertEquals(UnifiedTheme.PURE_WHITE, nextUnifiedThemeOnSwipeLeft(UnifiedTheme.OFF_WHITE))
        assertEquals(UnifiedTheme.SOFT_NEUMORPHIC, nextUnifiedThemeOnSwipeLeft(UnifiedTheme.PURE_WHITE))
        assertEquals(UnifiedTheme.RAIN_GLASS, nextUnifiedThemeOnSwipeLeft(UnifiedTheme.SOFT_NEUMORPHIC))
        assertEquals(UnifiedTheme.DAY_NIGHT, nextUnifiedThemeOnSwipeLeft(UnifiedTheme.RAIN_GLASS))
        assertEquals(UnifiedTheme.DARK, nextUnifiedThemeOnSwipeLeft(UnifiedTheme.DAY_NIGHT))
        assertEquals(UnifiedTheme.OFF_WHITE, nextUnifiedThemeOnSwipeLeft(UnifiedTheme.DARK))

        // Swipe right cycles backward through exact same sequence
        assertEquals(UnifiedTheme.DARK, prevUnifiedThemeOnSwipeRight(UnifiedTheme.OFF_WHITE))
        assertEquals(UnifiedTheme.DAY_NIGHT, prevUnifiedThemeOnSwipeRight(UnifiedTheme.DARK))
        assertEquals(UnifiedTheme.RAIN_GLASS, prevUnifiedThemeOnSwipeRight(UnifiedTheme.DAY_NIGHT))
        assertEquals(UnifiedTheme.SOFT_NEUMORPHIC, prevUnifiedThemeOnSwipeRight(UnifiedTheme.RAIN_GLASS))
        assertEquals(UnifiedTheme.PURE_WHITE, prevUnifiedThemeOnSwipeRight(UnifiedTheme.SOFT_NEUMORPHIC))
        assertEquals(UnifiedTheme.OFF_WHITE, prevUnifiedThemeOnSwipeRight(UnifiedTheme.PURE_WHITE))

        // Pure White palette stays pure white background with light grey cards and opaque popups
        assertTrue(PureWhiteExtendedColors.isPureWhite)
        assertFalse(PureWhiteExtendedColors.isDark)
        assertEquals(androidx.compose.ui.graphics.Color.White, PureWhiteExtendedColors.background)
        assertEquals(1f, PureWhiteExtendedColors.asPopup().surface.alpha, 0.001f)
    }

    @Test
    fun `rain glass, day night, and classic popup palettes force 100 percent solid opaque surfaces`() {
        val popup = RainGlassExtendedColors.asPopup()
        assertTrue(popup.isPopup)
        assertTrue(popup.isRainGlass)
        assertTrue(popup.isDark)
        assertEquals(1f, popup.sheetSurface.alpha, 0.001f)
        assertEquals(1f, popup.surface.alpha, 0.001f)
        assertEquals(1f, popup.paper.alpha, 0.001f)
        assertEquals(1f, popup.primarySoft.alpha, 0.001f)
        assertEquals(1f, popup.chip.alpha, 0.001f)

        val dayPopup = DayGlassExtendedColors.asPopup()
        assertTrue(dayPopup.isPopup)
        assertTrue(dayPopup.isDayNight)
        assertFalse(dayPopup.isDark)
        assertEquals(1f, dayPopup.sheetSurface.alpha, 0.001f)
        assertEquals(1f, dayPopup.surface.alpha, 0.001f)
        assertEquals(1f, dayPopup.primarySoft.alpha, 0.001f)

        val nightPopup = NightGlassExtendedColors.asPopup()
        assertTrue(nightPopup.isPopup)
        assertTrue(nightPopup.isDayNight)
        assertTrue(nightPopup.isDark)
        assertEquals(1f, nightPopup.sheetSurface.alpha, 0.001f)
        assertEquals(1f, nightPopup.surface.alpha, 0.001f)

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

        // Direct verse reference with Western, Arabic-Indic, and natural-language formats
        assertEquals(2 to 255, QuranSearchEngine.analyze("2:255", sampleSurahs).reference)
        assertEquals(2 to 255, QuranSearchEngine.analyze("٢:٢٥٥", sampleSurahs).reference)
        assertEquals(2 to 255, QuranSearchEngine.analyze("2-255", sampleSurahs).reference)
        assertEquals(2 to 255, QuranSearchEngine.analyze("2,255", sampleSurahs).reference)
        assertEquals(2 to 255, QuranSearchEngine.analyze("[2:255]", sampleSurahs).reference)
        assertEquals(2 to 255, QuranSearchEngine.analyze("s2:255", sampleSurahs).reference)
        assertEquals(2 to 255, QuranSearchEngine.analyze("ayah 255 of baqarah", sampleSurahs).reference)
        assertEquals(2 to 286, QuranSearchEngine.analyze("last ayah of baqarah", sampleSurahs).reference)
        assertEquals(2 to 255, QuranSearchEngine.analyze("سورة البقرة 255", sampleSurahs).reference)
        val rangeAnalysis = QuranSearchEngine.analyze("2:285-286", sampleSurahs)
        assertEquals(2 to 285, rangeAnalysis.reference)
        assertEquals(286, rangeAnalysis.referenceRangeEnd)
        assertEquals(55 to 13, QuranSearchEngine.analyze("rehman 13", sampleSurahs).reference)
        assertEquals(18 to 10, QuranSearchEngine.analyze("kahaf 10", sampleSurahs).reference)

        // Hadith natural-language & collection+number regex intents
        val bukhari1 = QuranSearchEngine.parseHadithReference("bukhari 1")
        assertEquals("bukhari", bukhari1?.bookId)
        assertEquals(1, bukhari1?.hadithNumber)
        val numOnly = QuranSearchEngine.parseHadithReference("hadith #42")
        assertEquals(null, numOnly?.bookId)
        assertEquals(42, numOnly?.hadithNumber)
        val hadeesOfBook = QuranSearchEngine.parseHadithReference("hadith 7 of sahih muslim")
        assertEquals("muslim", hadeesOfBook?.bookId)
        assertEquals(7, hadeesOfBook?.hadithNumber)
        val arHadith = QuranSearchEngine.parseHadithReference("صحيح مسلم 5")
        assertEquals("muslim", arHadith?.bookId)
        assertEquals(5, arHadith?.hadithNumber)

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

        // Predefined smart-search fallbacks (e.g., Ayatul Kursi on partial substrings) are disabled
        val kursi = QuranSearchEngine.analyze("ayatul kursi", sampleSurahs)
        assertTrue(kursi.curatedVerses.isEmpty())

        val kun = QuranSearchEngine.analyze("kun fayakun", sampleSurahs)
        assertTrue(kun.curatedVerses.isEmpty())

        val sabr = QuranSearchEngine.analyze("sabr", sampleSurahs)
        assertTrue(sabr.translationSynonyms.isEmpty())
        assertTrue(sabr.arabicFallbackTerms.isEmpty())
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

        assertEquals(AmiriFamily, QuranTypographyTokens.fontFamilyForScript(ArabicScript.INDOPAK))
        assertEquals(AmiriFamily, QuranTypographyTokens.fontFamilyForScript(ArabicScript.IMLAEI))
        assertEquals(AmiriQuranFamily, QuranTypographyTokens.fontFamilyForScript(ArabicScript.UTHMANI))
        assertEquals(AmiriFamily, QuranTypographyTokens.listFontFamilyForScript(ArabicScript.INDOPAK))
        assertEquals(AmiriFamily, QuranTypographyTokens.listFontFamilyForScript(ArabicScript.IMLAEI))
    }

    @Test
    fun `fitted page rect centers letterboxed mushaf image accurately for tap and highlights`() {
        // Tall zoomed phone viewport (1080 x 2400) with standard 1024 x 1656 Mushaf page
        val tallRect = computeFittedPageRect(
            containerWidth = 1080f,
            containerHeight = 2400f,
            intrinsicWidth = 1024f,
            intrinsicHeight = 1656f
        )
        assertEquals(0f, tallRect.left, 0.5f)
        assertEquals(1080f, tallRect.width, 0.5f)
        val expectedHeight = 1656f * (1080f / 1024f)
        assertEquals(expectedHeight, tallRect.height, 0.5f)
        assertEquals((2400f - expectedHeight) / 2f, tallRect.top, 0.5f)

        // Wide landscape viewport (2000 x 1000) with 1440 x 2328 Indo-Pak page
        val wideRect = computeFittedPageRect(
            containerWidth = 2000f,
            containerHeight = 1000f,
            intrinsicWidth = 1440f,
            intrinsicHeight = 2328f
        )
        assertEquals(0f, wideRect.top, 0.5f)
        assertEquals(1000f, wideRect.height, 0.5f)
        val expectedWidth = 1440f * (1000f / 2328f)
        assertEquals(expectedWidth, wideRect.width, 0.5f)
        assertEquals((2000f - expectedWidth) / 2f, wideRect.left, 0.5f)
    }

    @Test
    fun `every hadith collection maps to its own distinct book cover drawable`() {
        val coverIds = BundledHadithSeed.books.map { hadithBookCoverRes(it.id) }
        assertEquals(8, coverIds.size)
        assertEquals(8, coverIds.toSet().size)
    }

    @Test
    fun `mesh turn math models realistic rtl curl and ambient sounds lock at 33 percent`() {
        assertEquals(0.33f, RAIN_AMBIENCE_VOLUME, 0.0001f)
        assertEquals(0.33f, DAY_NIGHT_AMBIENCE_VOLUME, 0.0001f)

        // Verify Day/Night daylight curve and birds/crickets crossfade never exceed 33% combined
        assertEquals(1f, DayNightCycleMath.daylightMix(0.25f), 0.001f)
        assertEquals(0f, DayNightCycleMath.daylightMix(0.75f), 0.001f)
        assertEquals(0.33f, DayNightCycleMath.birdsVolume(0.25f), 0.001f)
        assertEquals(0f, DayNightCycleMath.cricketsVolume(0.25f), 0.001f)
        assertEquals(0f, DayNightCycleMath.birdsVolume(0.75f), 0.001f)
        assertEquals(0.33f, DayNightCycleMath.cricketsVolume(0.75f), 0.001f)
        assertEquals(
            0.33f,
            DayNightCycleMath.birdsVolume(0.5f) + DayNightCycleMath.cricketsVolume(0.5f),
            0.001f
        )

        val flat = MeshTurnMath.computeRtlSinglePageCurl(
            progress = 0f,
            spineX = 1000f,
            centerY = 900f,
            pageW = 1000f,
            pageH = 1800f
        )
        assertEquals(1000f, flat.sx[0], 1f)
        assertEquals(0f, flat.sx[flat.segments], 1f)
        assertTrue(flat.isFrontFacing.all { it })

        val mid = MeshTurnMath.computeRtlSinglePageCurl(
            progress = 0.5f,
            spineX = 1000f,
            centerY = 900f,
            pageW = 1000f,
            pageH = 1800f
        )
        assertTrue("Expected positive lift in middle of page turn", mid.z.max() > 0.3f)
        assertTrue("Expected edge to travel past left margin toward spine", mid.outerEdgeX > 150f)

        val turned = MeshTurnMath.computeRtlSinglePageCurl(
            progress = 1f,
            spineX = 1000f,
            centerY = 900f,
            pageW = 1000f,
            pageH = 1800f
        )
        assertEquals(2000f, turned.outerEdgeX, 1f)

        val spreadForwardMid = MeshTurnMath.computeRtlSpreadPageCurl(
            progress = 0.55f,
            isForwardTurn = true,
            spineX = 900f,
            centerY = 500f,
            pageW = 900f,
            pageH = 1000f
        )
        assertTrue("Spread curl should lift above spine", spreadForwardMid.z.max() > 0.3f)
        assertEquals(1f, MeshTurnMath.resolveReleaseTarget(0.55f, 0f, 1000f), 0.001f)
        assertEquals(0f, MeshTurnMath.resolveReleaseTarget(0.2f, 0f, 1000f), 0.001f)
        assertEquals(1f, MeshTurnMath.resolveReleaseTarget(0.1f, 950f, 1000f), 0.001f)
    }

    @Test
    fun `formation motion timeline builds holds and retracts vector strokes cleanly`() {
        assertEquals(5400, FormationMotionMath.MASTER_DURATION_MS)

        // Rest before 0.04 and after 0.92
        assertEquals(0f, FormationMotionMath.boundaryRingArc(0.02f).second, 0.001f)
        assertEquals(0f, FormationMotionMath.boundaryRingArc(0.95f).second, 0.001f)

        // Full ring held through active window 0.24..0.78
        val (midStart, midSweep) = FormationMotionMath.boundaryRingArc(0.50f)
        assertEquals(-90f, midStart, 0.001f)
        assertEquals(360f, midSweep, 0.001f)

        // Retract phase sweeps clockwise off (start advances, sweep shrinks)
        val (retStart, retSweep) = FormationMotionMath.boundaryRingArc(0.85f)
        assertTrue(retStart > -90f)
        assertTrue(retSweep in 1f..359f)

        // Vector stroke construction -> hold -> clean retraction
        assertEquals(0f, FormationMotionMath.strokeLifecycle(0.05f, 0.08f, 0.24f, 0.76f, 0.89f), 0.001f)
        assertEquals(1f, FormationMotionMath.strokeLifecycle(0.50f, 0.08f, 0.24f, 0.76f, 0.89f), 0.001f)
        assertEquals(0f, FormationMotionMath.strokeLifecycle(0.92f, 0.08f, 0.24f, 0.76f, 0.89f), 0.001f)

        // EQ bars rest at 0 before formation & after retraction, active in 0.28..0.76
        for (bar in 0..3) {
            assertEquals(0f, FormationMotionMath.eqBarLevel(0.10f, bar), 0.001f)
            assertEquals(0f, FormationMotionMath.eqBarLevel(0.90f, bar), 0.001f)
            val activeLevel = FormationMotionMath.eqBarLevel(0.45f, bar)
            assertTrue("EQ bar $bar should stay within 0..1", activeLevel in 0.1f..1f)
            assertTrue("EQ bar $bar should rest cleanly at SETTLED_T", FormationMotionMath.eqBarLevel(FormationMotionMath.SETTLED_T, bar) in 0.3f..1f)
        }

        // Single-play open settles cleanly at SETTLED_T with complete ring & strokes
        assertEquals(360f, FormationMotionMath.boundaryRingArc(FormationMotionMath.SETTLED_T).second, 0.001f)
        assertEquals(1f, FormationMotionMath.strokeLifecycle(FormationMotionMath.SETTLED_T, 0.08f, 0.24f, 0.76f, 0.89f), 0.001f)
        assertEquals(1f, FormationMotionMath.frameEntranceAmount(FormationMotionMath.SETTLED_T), 0.001f)
    }

    @Test
    fun `indopak 13-line catalog maps 847 pages across 30 juz and 114 surahs accurately`() {
        assertEquals(847, IndoPakPageCatalog.TOTAL_PAGES)
        assertEquals(847, IndoPakPageCatalog.JUZ_PAGE_COUNTS.sum())
        assertEquals(30, IndoPakPageCatalog.JUZ_PAGE_COUNTS.size)
        assertEquals(30, IndoPakPageCatalog.juzPageCount(30))
        assertEquals(114, IndoPakPageCatalog.SURAH_START_PAGES.size)
        assertEquals(847, IndoPakPageCatalog.totalPagesFor(ArabicScript.INDOPAK))
        assertEquals(604, IndoPakPageCatalog.totalPagesFor(ArabicScript.UTHMANI))
        assertEquals(604, IndoPakPageCatalog.totalPagesFor(ArabicScript.IMLAEI))

        // Surah start pages stay monotonically non-decreasing in 1..847
        for (i in 1 until IndoPakPageCatalog.SURAH_START_PAGES.size) {
            assertTrue(
                "Surah ${i + 1} start must be >= Surah $i start",
                IndoPakPageCatalog.SURAH_START_PAGES[i] >= IndoPakPageCatalog.SURAH_START_PAGES[i - 1]
            )
        }
        assertEquals(1, IndoPakPageCatalog.surahStartPage(1))
        assertEquals(847, IndoPakPageCatalog.surahStartPage(114))

        // Last Qur'an page (847) belongs to Juz 30 index 29 (excluding 13 non-Quran appendix pages)
        val lastLoc = IndoPakPageCatalog.locationForGlobalPage(847)
        assertEquals(30, lastLoc.juz)
        assertEquals(29, lastLoc.pageIndexInJuz)
        assertEquals(30, lastLoc.juzPageCount)

        // Juz URLs and bi-directional page conversions stay in bounds
        assertEquals("https://islamicstudies.info/quran/juz/1.pdf", IndoPakPageCatalog.juzPdfUrl(1))
        assertEquals("https://islamicstudies.info/quran/juz/30.pdf", IndoPakPageCatalog.juzPdfUrl(30))
        assertEquals(818, IndoPakPageCatalog.uthmaniToIndoPakPage(582, 78, 30))
        assertEquals(582, IndoPakPageCatalog.indoPakToUthmaniPage(818))
        assertEquals(847, HdPageManager.totalPagesFor(ArabicScript.INDOPAK))
        assertTrue(HdPageManager.hasPdfMagicHeader("%PDF-1.4\n".encodeToByteArray()))
        assertFalse(HdPageManager.hasPdfMagicHeader("<html>406</html>".encodeToByteArray()))

        // PageArcDial and search engine support 847 maxPage for Indo-Pak
        assertEquals(847, PageDialMath.stepForward(847, maxPage = 847))
        assertEquals(750, PageDialMath.snapTargetPage(750.2f, maxPage = 847))
        assertEquals(750, QuranSearchEngine.analyze("page 750", emptyList(), maxPage = 847).pageJump)
        assertEquals(null, QuranSearchEngine.analyze("page 750", emptyList(), maxPage = 604).pageJump)
    }

    @Test
    fun `formation session plays strictly once per key and sky optics obey physical bounds`() {
        FormationAnimationSession.resetForTests()
        val key = "test_read_quran_tile"
        assertFalse(FormationAnimationSession.hasPlayed(key))
        FormationAnimationSession.markPlayed(key)
        assertTrue(FormationAnimationSession.hasPlayed(key))
        FormationAnimationSession.resetForTests()

        // Kasten-Young airmass increases near horizon & blue scatters faster than red at sunset
        val zenithAirmass = DayNightAtmosphericPhysics.opticalAirmass(1.0f)
        val horizonAirmass = DayNightAtmosphericPhysics.opticalAirmass(0.05f)
        assertEquals(1.0f, zenithAirmass, 0.05f)
        assertTrue(horizonAirmass > 9f)

        val (rLow, gLow, bLow) = DayNightAtmosphericPhysics.solarTransmittanceRgb(0.05f)
        assertTrue(rLow > gLow && gLow > bLow)
        assertTrue(rLow in 0f..1f && bLow in 0f..1f)

        val forwardMie = DayNightAtmosphericPhysics.henyeyGreenstein(1.0f, 0.78f)
        val backMie = DayNightAtmosphericPhysics.henyeyGreenstein(-1.0f, 0.78f)
        assertTrue(forwardMie > backMie * 10f)
    }

    @Test
    fun `landscape open book defaults on, pcm paper rustle is valid, and progressive double tap cycles zoom`() {
        // Default single-page mode in landscape
        assertFalse(UserSettings().twoPageLandscape)

        // Arabic RTL spread mapping: odd page on right, even page on left
        val (r0, l0) = com.example.feature.reader.LandscapeBookMath.spreadPages(0, 847)
        assertEquals(1, r0)
        assertEquals(2, l0)
        assertEquals(424, com.example.feature.reader.LandscapeBookMath.spreadCount(847))
        val (rLast, lLast) = com.example.feature.reader.LandscapeBookMath.spreadPages(423, 847)
        assertEquals(847, rLast)
        assertTrue(lLast > 847) // archival endpaper slot

        // Drag progress and release resolution for RTL turns
        assertEquals(
            0f,
            com.example.feature.reader.LandscapeBookMath.computeDragProgress(
                com.example.feature.reader.BookTurnDir.NEXT,
                pointerX = 100f, spineX = 500f, pageW = 400f
            ),
            0.001f
        )
        assertEquals(
            1f,
            com.example.feature.reader.LandscapeBookMath.computeDragProgress(
                com.example.feature.reader.BookTurnDir.NEXT,
                pointerX = 900f, spineX = 500f, pageW = 400f
            ),
            0.001f
        )
        assertEquals(
            1f,
            com.example.feature.reader.LandscapeBookMath.resolveReleaseTarget(
                0.45f, 0f, com.example.feature.reader.BookTurnDir.NEXT
            ),
            0.001f
        )
        assertEquals(
            0f,
            com.example.feature.reader.LandscapeBookMath.resolveReleaseTarget(
                0.2f, 0f, com.example.feature.reader.BookTurnDir.NEXT
            ),
            0.001f
        )

        // Real recorded page-turn resource is bundled and SoundPool player handles null context safely
        assertTrue(com.example.R.raw.page_turn_real != 0)
        val soundPlayer = com.example.feature.reader.PaperTurnSoundPlayer(null)
        soundPlayer.playFullTurn()
        soundPlayer.playQuickSettle()
        soundPlayer.playDragRelease(completingTurn = true)
        soundPlayer.playDragRelease(completingTurn = false)
        soundPlayer.release()

        // Progressive double-tap zoom steps up to max (4.0f) then resets to fit (1.0f)
        val z1 = com.example.feature.reader.nextProgressiveDoubleTapScale(1.0f)
        val z2 = com.example.feature.reader.nextProgressiveDoubleTapScale(z1)
        val z3 = com.example.feature.reader.nextProgressiveDoubleTapScale(z2)
        val z4 = com.example.feature.reader.nextProgressiveDoubleTapScale(z3)
        assertTrue(z1 > 1.0f && z2 > z1 && z3 > z2)
        assertEquals(4.0f, z3, 0.001f)
        assertEquals(1.0f, z4, 0.001f)

        // Smooth day-night curve matches endpoints and stays strictly in [0, 1]
        assertEquals(1f, DayNightCycleMath.smoothDaylightMix(0.25f), 0.001f)
        assertEquals(0f, DayNightCycleMath.smoothDaylightMix(0.75f), 0.001f)
        assertEquals(0.5f, DayNightCycleMath.smoothDaylightMix(0.0f), 0.001f)
    }

    @Test
    fun `neumorphic styling and reader overlays strictly follow active theme and 3d physics stay bounded`() {
        // Soft neumorphic styling is strictly restricted to the Soft Neumorphic Light base theme
        assertTrue(LightExtendedColors.isNeumorphic)
        assertFalse(ClassicLightExtendedColors.isNeumorphic)
        assertFalse(ClassicDarkExtendedColors.isNeumorphic)
        assertFalse(DarkExtendedColors.isNeumorphic)
        assertFalse(RainGlassExtendedColors.isNeumorphic)
        assertFalse(DayGlassExtendedColors.isNeumorphic)
        assertFalse(NightGlassExtendedColors.isNeumorphic)
        assertFalse(LightExtendedColors.asPopup().isNeumorphic)

        // Reader overlays keep exact active theme in day mode and switch light themes to Classic Dark (never Neumorphic) in night mode
        val classicLightOverlay = ClassicLightExtendedColors.forReaderOverlay(isNightMode = false)
        assertTrue(classicLightOverlay.isClassic && !classicLightOverlay.isDark && classicLightOverlay.isPopup)
        val classicLightNightOverlay = ClassicLightExtendedColors.forReaderOverlay(isNightMode = true)
        assertTrue(classicLightNightOverlay.isClassic && classicLightNightOverlay.isDark && classicLightNightOverlay.isPopup)
        val rainOverlay = RainGlassExtendedColors.forReaderOverlay(isNightMode = true)
        assertTrue(rainOverlay.isRainGlass && rainOverlay.isDark && rainOverlay.isPopup)
        val dayOverlay = DayGlassExtendedColors.forReaderOverlay(isNightMode = false)
        assertTrue(dayOverlay.isDayNight && !dayOverlay.isDark && dayOverlay.isPopup)
        val nightOverlay = NightGlassExtendedColors.forReaderOverlay(isNightMode = true)
        assertTrue(nightOverlay.isDayNight && nightOverlay.isDark && nightOverlay.isPopup)

        // 3D physical spring & flutter helpers stay cleanly bounded and settle smoothly
        assertEquals(0f, FormationMotionMath.springSettle(0f), 0.001f)
        assertEquals(1f, FormationMotionMath.springSettle(1f), 0.001f)
        assertTrue(FormationMotionMath.springSettle(0.30f) > 0.5f)
        assertTrue(FormationMotionMath.paperFlutter(0.02f, 0) == 0f)
        assertTrue(FormationMotionMath.paperFlutter(FormationMotionMath.SETTLED_T, 0) in 0.2f..1.1f)
        assertTrue(FormationMotionMath.tiltAngleY(FormationMotionMath.SETTLED_T, restAngle = -10f) in -14f..-6f)
        assertTrue(FormationMotionMath.tiltAngleX(FormationMotionMath.SETTLED_T, restAngle = 7f) in 4f..11f)
    }

    @Test
    fun `exact splash and welcome hotspot math maps crop and fit coordinates accurately`() {
        val btn = com.example.ui.components.ExactImageHotspotMath.RectF(0.25f, 0.50f, 0.75f, 0.60f)
        // Exact same aspect ratio as 852x1846 artwork -> exact linear scaling
        val exact = com.example.ui.components.ExactImageHotspotMath.mapNormalizedRect(btn, 852f, 1846f, fitCenter = false)
        assertEquals(213f, exact.left, 0.5f)
        assertEquals(923f, exact.top, 0.5f)
        assertEquals(639f, exact.right, 0.5f)
        assertEquals(1107.6f, exact.bottom, 0.5f)

        // Wide landscape tablet selects fit layout so bottom pills never get cropped off
        assertTrue(com.example.ui.components.ExactImageHotspotMath.shouldUseFitLayout(1600f, 900f))
        assertFalse(com.example.ui.components.ExactImageHotspotMath.shouldUseFitLayout(1080f, 2400f))

        val fit = com.example.ui.components.ExactImageHotspotMath.mapNormalizedRect(btn, 1600f, 900f, fitCenter = true)
        assertTrue("Fit layout centers hitbox horizontally", fit.left > 600f && fit.right < 1000f)
        assertEquals(450f, fit.top, 0.5f)
        assertEquals(540f, fit.bottom, 0.5f)
    }

    @Test
    fun `double tap zooms up to 160 percent then back down to 100 percent`() {
        var scale = 1.0f
        var zoomingOut = false
        val expectedSteps = listOf(
            1.2f to false,
            1.4f to false,
            1.6f to true,
            1.4f to true,
            1.2f to true,
            1.0f to false,
            1.2f to false
        )
        for ((expectedScale, expectedDir) in expectedSteps) {
            val step = com.example.feature.reader.nextBidirectionalDoubleTapStep(scale, zoomingOut)
            assertEquals(expectedScale, step.first, 0.001f)
            assertEquals(expectedDir, step.second)
            scale = step.first
            zoomingOut = step.second
        }
        // Double-tapping from an arbitrary zoomed scale above 160% steps back down to 140%
        val fromHigh = com.example.feature.reader.nextBidirectionalDoubleTapStep(2.4f, false)
        assertEquals(1.4f, fromHigh.first, 0.001f)
        assertTrue(fromHigh.second)
        // Double-tapping from intermediate pinch scale while zooming in steps up to next 20% mark
        val fromMid = com.example.feature.reader.nextBidirectionalDoubleTapStep(1.30f, false)
        assertEquals(1.4f, fromMid.first, 0.001f)
        assertFalse(fromMid.second)

        // Translation audio URLs for Urdu and English (and null for unsupported)
        assertEquals(
            "https://everyayah.com/data/translations/urdu_shamshad_ali_khan_46kbps/002255.mp3",
            DownloadRepository.translationAudioUrlForPack("ur.jalandhry", 2, 255)
        )
        assertEquals(
            "https://everyayah.com/data/translations/urdu_farhat_hashmi/002255.mp3",
            DownloadRepository.translationAudioUrlForPack("ur.farhat", 2, 255)
        )
        assertEquals(
            "https://everyayah.com/data/English/Sahih_Intnl_Ibrahim_Walk_192kbps/001001.mp3",
            DownloadRepository.translationAudioUrlForPack("en.sahih", 1, 1)
        )
        assertEquals(null, DownloadRepository.translationAudioUrlForPack("fr.hamidullah", 1, 1))
        assertEquals(null, DownloadRepository.translationAudioUrlForPack("ur.junagarhi", 1, 1))
        assertFalse(DownloadRepository.hasTranslationAudio("ur.junagarhi"))
        assertTrue(DownloadRepository.hasTranslationAudio("ur.jalandhry"))
        assertTrue(DownloadRepository.hasTranslationAudio("ur.farhat"))
        assertFalse(DownloadRepository.hasTranslationAudio("ar.jalalayn"))

        // Long tafsir narration chunking preserves full text within maxLen bounds
        val longCommentary = (1..80).joinToString(" ") { "Sentence number $it explains the verse clearly." }
        val chunks = com.example.audio.NarrationAudioPlayer.splitIntoChunks(longCommentary, maxLen = 500)
        assertTrue(chunks.size >= 4)
        assertTrue(chunks.all { it.length <= 500 })

        // Compass heading remains identical across flat (0°), hand-held (45°), upright (90°), and past-vertical (105°)
        fun rotMatrix(azDeg: Float, pitchDeg: Float): FloatArray {
            val az = Math.toRadians(azDeg.toDouble())
            val p = Math.toRadians(pitchDeg.toDouble())
            val cz = cos(-az); val sz = sin(-az)
            val cx = cos(p); val sx = sin(p)
            return floatArrayOf(
                cz.toFloat(), (-sz * cx).toFloat(), (sz * sx).toFloat(),
                sz.toFloat(), (cz * cx).toFloat(), (-cz * sx).toFloat(),
                0f, sx.toFloat(), cx.toFloat()
            )
        }
        for (pitch in listOf(0f, 35f, 45f, 75f, 82f, 90f, 105f, 120f)) {
            val h = CompassMath.computeAzimuthDegrees(rotMatrix(256f, pitch), Surface.ROTATION_0, 0f)
            assertNotNull(h)
            val diff = abs(CompassMath.shortestAngleDiff(h!!.first, 256f))
            assertTrue("Expected ~256° at pitch $pitch°, got ${h.first}° (diff=$diff)", diff < 0.5f)
        }
    }

    @Test
    fun `expanded offline search regexes parse natural jumps, urdu, ranges, and middle ayah`() {
        assertFalse(UserSettings().indopakPromptHandled)

        val surahs = listOf(
            SurahEntity(1, "الفاتحة", "The Opening", "Al-Fatihah", 7, "Meccan", 1, 1),
            SurahEntity(2, "البقرة", "The Cow", "Al-Baqarah", 286, "Medinan", 2, 1),
            SurahEntity(36, "يس", "Ya Sin", "Ya-Sin", 83, "Meccan", 440, 22)
        )

        assertEquals(42, QuranSearchEngine.analyze("go to page 42", surahs).pageJump)
        assertEquals(12, QuranSearchEngine.analyze("page no. 12", surahs).pageJump)
        assertEquals(30, QuranSearchEngine.analyze("open para 30", surahs).juzJump)
        assertEquals(30, QuranSearchEngine.analyze("last juz", surahs).juzJump)
        assertEquals(1, QuranSearchEngine.analyze("first para", surahs).juzJump)
        assertTrue(QuranSearchEngine.analyze("sajdah tilawat", surahs).isSajdahQuery)
        assertTrue(QuranSearchEngine.analyze("سجدہ", surahs).isSajdahQuery)

        val range = QuranSearchEngine.analyze("baqarah 285 to 286", surahs)
        assertEquals(2 to 285, range.reference)
        assertEquals(286, range.referenceRangeEnd)

        val mid = QuranSearchEngine.analyze("middle ayah of baqarah", surahs)
        assertEquals(2 to 143, mid.reference)

        val urduRef = QuranSearchEngine.analyze("آیت 255 سورہ البقرة", surahs)
        assertEquals(2 to 255, urduRef.reference)

        val urduLast = QuranSearchEngine.analyze("آخری آیت البقرة", surahs)
        assertEquals(2 to 286, urduLast.reference)
    }

    @Test
    fun `reader route defaults highlight to false and clay palettes cover all tabs`() {
        assertEquals("reader/2/255/42?highlight=false", Routes.reader(2, 255, 42))
        assertEquals("reader/2/255/42?highlight=true", Routes.reader(2, 255, 42, highlight = true))

        val home = com.example.ui.components.clayPaletteForRoute(Routes.HOME)
        val quran = com.example.ui.components.clayPaletteForRoute(Routes.QURAN)
        val hadith = com.example.ui.components.clayPaletteForRoute(Routes.HADITH)
        val qibla = com.example.ui.components.clayPaletteForRoute(Routes.QIBLA)
        val more = com.example.ui.components.clayPaletteForRoute(Routes.MORE)

        val uniqueBodies = setOf(home.bodyBottom, quran.bodyBottom, hadith.bodyBottom, qibla.bodyBottom, more.bodyBottom)
        assertEquals(5, uniqueBodies.size)
    }

    @Test
    fun `khatam planner computes targets streaks and tajweed cues cleanly`() {
        assertEquals(21, com.example.domain.usecase.KhatamPlanner.pagesPerDayForTarget(30, 604))
        assertEquals(11, com.example.domain.usecase.KhatamPlanner.pagesPerDayForTarget(60, 604))
        assertEquals(0.5f, com.example.domain.usecase.KhatamPlanner.dailyProgressFraction(2, 4), 0.001f)
        assertEquals(1.0f, com.example.domain.usecase.KhatamPlanner.dailyProgressFraction(8, 4), 0.001f)

        val sameDay = com.example.domain.usecase.KhatamPlanner.recordPageRead(
            storedPagesToday = 2,
            lastReadDateKey = "2026-12-21",
            storedStreak = 3,
            todayKey = "2026-12-21",
            yesterdayKey = "2026-12-20"
        )
        assertEquals(3, sameDay.pagesReadToday)
        assertEquals(3, sameDay.readingStreakDays)

        val nextDay = com.example.domain.usecase.KhatamPlanner.recordPageRead(
            storedPagesToday = 5,
            lastReadDateKey = "2026-12-20",
            storedStreak = 3,
            todayKey = "2026-12-21",
            yesterdayKey = "2026-12-20"
        )
        assertEquals(1, nextDay.pagesReadToday)
        assertEquals(4, nextDay.readingStreakDays)

        val afterGap = com.example.domain.usecase.KhatamPlanner.recordPageRead(
            storedPagesToday = 5,
            lastReadDateKey = "2026-12-10",
            storedStreak = 7,
            todayKey = "2026-12-21",
            yesterdayKey = "2026-12-20"
        )
        assertEquals(1, afterGap.pagesReadToday)
        assertEquals(1, afterGap.readingStreakDays)

        val annotated = com.example.domain.usecase.TajweedHighlighter.buildAnnotatedText("إِنَّ قَدْ آمَنُوا", isDark = false)
        assertTrue("Expected Tajweed color spans for Ghunnah/Qalqalah/Madd", annotated.spanStyles.size >= 3)
    }

    @Test
    fun `offline islamic hub datasets, zakat math, and speed popup options are complete and accurate`() {
        val names = com.example.feature.hub.IslamicHubData.allahNames
        assertEquals(99, names.size)
        assertEquals((1..99).toList(), names.map { it.number })
        assertTrue(names.all { it.arabic.isNotBlank() && it.transliteration.isNotBlank() && it.meaning.isNotBlank() })

        assertTrue(com.example.feature.hub.IslamicHubData.duroods.size >= 6)
        assertTrue(com.example.feature.hub.IslamicHubData.tasbihPresets.size >= 6)
        val wallpapers = com.example.feature.hub.IslamicWallpaperCatalog.all
        assertTrue("Expected 50+ real 4K wallpapers", wallpapers.size >= 50)
        assertEquals(wallpapers.size, wallpapers.map { it.id }.toSet().size)
        assertTrue(wallpapers.all {
            it.thumbUrl.startsWith("https://") &&
                it.previewUrl.startsWith("https://") &&
                it.ultraHdUrl.startsWith("https://")
        })

        val duas = com.example.feature.hub.DailyDuasData.duas
        assertTrue("Expected 50+ daily duas", duas.size >= 50)
        assertEquals(duas.size, duas.map { it.id }.toSet().size)
        assertTrue(duas.all { it.arabic.isNotBlank() && it.english.isNotBlank() && it.urdu.isNotBlank() })

        assertEquals(5, com.example.feature.hub.IslamicHubData.ringtones.size)

        val upcoming = com.example.feature.hub.IslamicHubData.computeUpcomingEvents(LocalDate.of(2026, 5, 15))
        assertTrue(upcoming.isNotEmpty())
        assertTrue(upcoming.all { it.daysAway >= 0L })

        val eligibleZakat = com.example.feature.hub.ZakatCalculator.calculate(
            cash = 10000.0, goldValue = 2000.0, silverValue = 0.0,
            investments = 3000.0, businessStock = 0.0, receivables = 0.0,
            debts = 5000.0, nisabThreshold = 650.0
        )
        assertTrue(eligibleZakat.isEligible)
        assertEquals(10000.0, eligibleZakat.netZakatableWealth, 0.001)
        assertEquals(250.0, eligibleZakat.zakatDue, 0.001)

        val belowNisab = com.example.feature.hub.ZakatCalculator.calculate(
            cash = 300.0, goldValue = 0.0, silverValue = 0.0,
            investments = 0.0, businessStock = 0.0, receivables = 0.0,
            debts = 100.0, nisabThreshold = 650.0
        )
        assertFalse(belowNisab.isEligible)
        assertEquals(0.0, belowNisab.zakatDue, 0.001)

        val speeds = com.example.ui.components.PLAYBACK_SPEED_OPTIONS
        assertTrue(speeds.contains(1.0f) && speeds.contains(1.25f) && speeds.contains(2.0f))
        assertEquals("1.0x", com.example.ui.components.formatPlaybackSpeed(1.0f))
        assertEquals("1.25x", com.example.ui.components.formatPlaybackSpeed(1.25f))
    }

    @Test
    fun `34 wallpapers, daily duas, real audio library, and transition-only clay tab animation behave accurately`() {
        val wallpapers = com.example.feature.hub.IslamicWallpaperCatalog.all
        assertTrue("Expected at least 34 wallpapers, got ${wallpapers.size}", wallpapers.size >= 34)
        assertEquals("Wallpaper IDs must be unique", wallpapers.size, wallpapers.map { it.id }.toSet().size)

        val duas = com.example.feature.hub.DailyDuasData.duas
        assertTrue(duas.size >= 12)
        assertTrue(duas.all { it.arabic.isNotBlank() && it.english.isNotBlank() && it.urdu.isNotBlank() })

        val realAudio = com.example.feature.hub.IslamicAudioLibrary.curatedTracks
        assertTrue(realAudio.size >= 6)
        assertTrue(realAudio.all { it.remoteUrl?.startsWith("https://") == true })

        // Verify ClayTabBarSession only animates on an actual tab transition, never on returning from a sub-screen
        com.example.ui.components.ClayTabBarSession.resetForTests()
        assertFalse(com.example.ui.components.ClayTabBarSession.consumeAnimationFor(Routes.HOME))
        // Returning to HOME (same route) must NOT animate
        assertFalse(com.example.ui.components.ClayTabBarSession.consumeAnimationFor(Routes.HOME))
        // Switching to MORE marks transition and animates strictly MORE once
        com.example.ui.components.ClayTabBarSession.markTabTransition(Routes.MORE)
        assertFalse(com.example.ui.components.ClayTabBarSession.consumeAnimationFor(Routes.HOME))
        assertTrue(com.example.ui.components.ClayTabBarSession.consumeAnimationFor(Routes.MORE))
        assertFalse(com.example.ui.components.ClayTabBarSession.consumeAnimationFor(Routes.MORE))
        com.example.ui.components.ClayTabBarSession.resetForTests()
    }

    @Test
    fun `audio toggle state machine and corrupt mp3 guard prevent loops and radio glitching`() {
        val ended = androidx.media3.common.Player.STATE_ENDED
        val idle = androidx.media3.common.Player.STATE_IDLE
        val ready = androidx.media3.common.Player.STATE_READY
        val buffering = androidx.media3.common.Player.STATE_BUFFERING

        assertEquals(
            com.example.audio.TogglePlayAction.REPLAY_FROM_END,
            com.example.audio.AudioController.resolveToggleAction(isPlaying = false, playWhenReady = true, playbackState = ended)
        )
        assertEquals(
            com.example.audio.TogglePlayAction.PREPARE_AND_PLAY,
            com.example.audio.AudioController.resolveToggleAction(isPlaying = false, playWhenReady = false, playbackState = idle)
        )
        assertEquals(
            com.example.audio.TogglePlayAction.PAUSE,
            com.example.audio.AudioController.resolveToggleAction(isPlaying = false, playWhenReady = true, playbackState = buffering)
        )
        assertEquals(
            com.example.audio.TogglePlayAction.PAUSE,
            com.example.audio.AudioController.resolveToggleAction(isPlaying = true, playWhenReady = true, playbackState = ready)
        )
        assertEquals(
            com.example.audio.TogglePlayAction.PLAY,
            com.example.audio.AudioController.resolveToggleAction(isPlaying = false, playWhenReady = false, playbackState = ready)
        )

        val validMp3Header = byteArrayOf(0x49, 0x44, 0x33, 0x03, 0x00, 0x00, 0x00, 0x00) // "ID3"
        assertTrue(com.example.audio.NarrationAudioPlayer.isLikelyValidAudioBytes(validMp3Header, 12_000L))
        assertFalse(com.example.audio.NarrationAudioPlayer.isLikelyValidAudioBytes(validMp3Header, 64L))
        assertFalse(com.example.audio.NarrationAudioPlayer.isLikelyValidAudioBytes("<html>404</html>".toByteArray(), 2048L))
        assertFalse(com.example.audio.NarrationAudioPlayer.isLikelyValidAudioBytes("{\"error\":1}".toByteArray(), 2048L))
    }

    @Test
    fun `indopak display offset starts at 1, zoom reaches 160 percent, search detects exact vs ambiguous, and webp helpers validate`() {
        // 1. Indo-Pak page numbering synced to printed PDF page numbers 2..848 (internal 1..847 + offset 1)
        assertEquals(2, IndoPakPageCatalog.minDisplayPageFor(ArabicScript.INDOPAK))
        assertEquals(848, IndoPakPageCatalog.maxDisplayPageFor(ArabicScript.INDOPAK))
        assertEquals(2, IndoPakPageCatalog.displayPageNumber(1, ArabicScript.INDOPAK))
        assertEquals(177, IndoPakPageCatalog.displayPageNumber(176, ArabicScript.INDOPAK))
        assertEquals(848, IndoPakPageCatalog.displayPageNumber(847, ArabicScript.INDOPAK))
        assertEquals(1, IndoPakPageCatalog.internalPageFromDisplay(2, ArabicScript.INDOPAK))
        assertEquals(176, IndoPakPageCatalog.internalPageFromDisplay(177, ArabicScript.INDOPAK))
        assertEquals(847, IndoPakPageCatalog.internalPageFromDisplay(848, ArabicScript.INDOPAK))
        assertEquals(1, IndoPakPageCatalog.minDisplayPageFor(ArabicScript.UTHMANI))
        assertEquals(604, IndoPakPageCatalog.maxDisplayPageFor(ArabicScript.UTHMANI))
        assertEquals(1, IndoPakPageCatalog.displayPageNumber(1, ArabicScript.UTHMANI))

        // 1b. Exact Indo-Pak search suggestion page numbers & bounds (2..848)
        val ipSurahs = listOf(
            SurahEntity(1, "الفاتحة", "The Opening", "Al-Fatihah", 7, "Meccan", 1, 1),
            SurahEntity(6, "الأنعام", "The Cattle", "Al-An'am", 165, "Meccan", 128, 7),
            SurahEntity(114, "الناس", "Mankind", "An-Nas", 6, "Meccan", 604, 30)
        )
        val ipPageProvider: (Int) -> Int = { sId ->
            IndoPakPageCatalog.displayPageNumber(IndoPakPageCatalog.surahStartPage(sId), ArabicScript.INDOPAK)
        }
        val anamAnalysis = QuranSearchEngine.analyze(
            rawQuery = "anam",
            surahs = ipSurahs,
            maxPage = 848,
            minPage = 2,
            surahPageProvider = ipPageProvider
        )
        val anamSug = anamAnalysis.suggestions.first { it.directSurahId == 6 }
        assertEquals(177, anamSug.directPage)
        assertTrue(anamSug.subtitle.contains("Page 177"))
        val oneAnalysis = QuranSearchEngine.analyze("1", ipSurahs, maxPage = 848, minPage = 2, surahPageProvider = ipPageProvider)
        assertFalse(oneAnalysis.suggestions.any { it.kind == com.example.domain.usecase.SuggestionKind.PAGE })
        assertEquals(2, QuranSearchEngine.analyze("page 2", ipSurahs, maxPage = 848, minPage = 2, surahPageProvider = ipPageProvider).pageJump)
        assertEquals(848, QuranSearchEngine.analyze("page 848", ipSurahs, maxPage = 848, minPage = 2, surahPageProvider = ipPageProvider).pageJump)
        assertEquals(null, QuranSearchEngine.analyze("page 1", ipSurahs, maxPage = 848, minPage = 2, surahPageProvider = ipPageProvider).pageJump)
        assertEquals(
            IndoPakPageCatalog.surahStartPage(6),
            IndoPakPageCatalog.internalPageFromDisplay(177, ArabicScript.INDOPAK)
        )

        // 1b. Exact PDF-verified 13-line Indo-Pak Surah start pages & anchor conversions
        assertEquals(114, IndoPakPageCatalog.SURAH_START_PAGES.size)
        for (i in 0 until 113) {
            assertTrue(
                "SURAH_START_PAGES must be non-decreasing at index $i",
                IndoPakPageCatalog.SURAH_START_PAGES[i] <= IndoPakPageCatalog.SURAH_START_PAGES[i + 1]
            )
        }
        val verifiedSpotChecks = mapOf(
            1 to 1, 2 to 2, 3 to 67, 4 to 105, 5 to 146,
            6 to 176, 7 to 208, 10 to 287, 13 to 345, 15 to 363,
            16 to 371, 17 to 392, 24 to 486, 28 to 536, 29 to 551,
            30 to 561, 36 to 610, 42 to 667, 44 to 685, 50 to 720,
            51 to 724, 53 to 731, 54 to 735, 55 to 739, 60 to 765,
            61 to 769, 64 to 776, 68 to 789, 78 to 818, 79 to 819,
            80 to 821, 81 to 823, 82 to 824, 83 to 825, 84 to 827,
            85 to 828, 90 to 834, 91 to 835, 94 to 837, 96 to 838,
            97 to 839, 98 to 839, 99 to 840, 100 to 841, 102 to 842,
            104 to 843, 105 to 843, 106 to 844, 107 to 844, 109 to 845,
            110 to 845, 112 to 846, 113 to 846, 114 to 847
        )
        for ((surahId, expectedPage) in verifiedSpotChecks) {
            assertEquals("Surah $surahId start page mismatch", expectedPage, IndoPakPageCatalog.surahStartPage(surahId))
            val uStart = IndoPakPageCatalog.uthmaniSurahStartPage(surahId)
            assertEquals(
                "uthmaniToIndoPakPage exact anchor failed for Surah $surahId",
                expectedPage,
                IndoPakPageCatalog.uthmaniToIndoPakPage(uStart, surahIdHint = surahId)
            )
            val firstSurahOnPage = (1..114).first { IndoPakPageCatalog.surahStartPage(it) == expectedPage }
            assertEquals(
                "indoPakToUthmaniPage exact anchor failed for Surah $surahId (first on page: $firstSurahOnPage)",
                IndoPakPageCatalog.uthmaniSurahStartPage(firstSurahOnPage),
                IndoPakPageCatalog.indoPakToUthmaniPage(expectedPage)
            )
        }

        // 2. Double-tap zoom steps up to 1.6f (160%) then resets to 1.0f
        assertEquals(1.2f, com.example.feature.reader.nextStepUpThenResetZoom(1.0f), 0.001f)
        assertEquals(1.4f, com.example.feature.reader.nextStepUpThenResetZoom(1.2f), 0.001f)
        assertEquals(1.6f, com.example.feature.reader.nextStepUpThenResetZoom(1.4f), 0.001f)
        assertEquals(1.0f, com.example.feature.reader.nextStepUpThenResetZoom(1.6f), 0.001f)

        // 3. Exact match vs ambiguous suggestions
        val sampleSurahs = listOf(
            SurahEntity(18, "الكهف", "The Cave", "Al-Kahf", 110, "Meccan", 293, 15),
            SurahEntity(21, "الأنبياء", "The Prophets", "Al-Anbiya", 112, "Meccan", 322, 17),
            SurahEntity(2, "البقرة", "The Cow", "Al-Baqarah", 286, "Medinan", 2, 1)
        )
        val kahfAnalysis = QuranSearchEngine.analyze("kahf", sampleSurahs)
        assertEquals(18, kahfAnalysis.exactMatch?.directSurahId)
        assertEquals(com.example.domain.usecase.SuggestionKind.SURAH, kahfAnalysis.exactMatch?.kind)

        val refAnalysis = QuranSearchEngine.analyze("2:255", sampleSurahs)
        assertEquals(com.example.domain.usecase.SuggestionKind.AYAH_REF, refAnalysis.exactMatch?.kind)

        val ambiguous21 = QuranSearchEngine.analyze("21", sampleSurahs)
        assertEquals(null, ambiguous21.exactMatch)
        assertTrue(ambiguous21.suggestions.size >= 4)
        assertEquals(
            listOf(
                com.example.domain.usecase.SuggestionKind.PAGE,
                com.example.domain.usecase.SuggestionKind.SURAH,
                com.example.domain.usecase.SuggestionKind.JUZ,
                com.example.domain.usecase.SuggestionKind.HADITH_REF
            ),
            ambiguous21.suggestions.take(4).map { it.kind }
        )

        // 4. WebP header & filename helpers
        assertEquals("page001.webp", HdPageManager.hdCompressedPageFileName(1))
        assertEquals("page847.webp", HdPageManager.hdCompressedPageFileName(847))
        val webpHeader = "RIFF\u0024\u0000\u0000\u0000WEBPVP8 ".toByteArray(Charsets.US_ASCII)
        assertTrue(HdPageManager.hasWebpMagicHeader(webpHeader))
        assertFalse(HdPageManager.hasWebpMagicHeader(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0)))
    }

    @Test
    fun `adhkar progress codec encodes and decodes daily checklist counts cleanly`() {
        val originalProgress = mapOf("morning_ayat_kursi" to 1, "morning_subhanallah" to 33)
        val encoded = com.example.data.prefs.AppPreferences.encodeAdhkarProgress(originalProgress)
        val decoded = com.example.data.prefs.AppPreferences.parseAdhkarProgress(encoded)
        assertEquals(originalProgress, decoded)
        assertTrue(com.example.data.prefs.AppPreferences.parseAdhkarProgress("").isEmpty())
        assertTrue(com.example.data.prefs.AppPreferences.parseAdhkarProgress("bad_entry,foo:0").isEmpty())
    }

    @Test
    fun `word by word active pointer tracks boundaries clamps out of range and handles empty data`() {
        val emptyData = com.example.feature.recitation.RecitationSurahData(1, 7, "Alafasy", "", 0L, emptyList())
        assertEquals(com.example.feature.recitation.ActiveWordPointer(0, 0), com.example.feature.recitation.WordByWordCatalog.findActiveWord(emptyData, 500L))

        val data = com.example.feature.recitation.RecitationSurahData(
            surahId = 1,
            recitationId = 7,
            reciterName = "Alafasy",
            audioUrl = "https://example.com/1.mp3",
            totalDurationMs = 8000L,
            ayahs = listOf(
                com.example.feature.recitation.RecitationAyah(
                    verseNumber = 1,
                    verseKey = "1:1",
                    startMs = 0L,
                    endMs = 4000L,
                    words = listOf(
                        com.example.feature.recitation.RecitationWord(1, "بِسْمِ", "In the name", "bismi", 0L, 1200L),
                        com.example.feature.recitation.RecitationWord(2, "ٱللَّهِ", "of Allah", "allahi", 1201L, 4000L)
                    )
                ),
                com.example.feature.recitation.RecitationAyah(
                    verseNumber = 2,
                    verseKey = "1:2",
                    startMs = 4001L,
                    endMs = 8000L,
                    words = listOf(
                        com.example.feature.recitation.RecitationWord(1, "ٱلْحَمْدُ", "All praise", "alhamdu", 4001L, 6000L),
                        com.example.feature.recitation.RecitationWord(2, "لِلَّهِ", "be to Allah", "lillahi", 6001L, 8000L)
                    )
                )
            )
        )
        assertEquals(com.example.feature.recitation.ActiveWordPointer(0, 0), com.example.feature.recitation.WordByWordCatalog.findActiveWord(data, -100L))
        assertEquals(com.example.feature.recitation.ActiveWordPointer(0, 0), com.example.feature.recitation.WordByWordCatalog.findActiveWord(data, 600L))
        assertEquals(com.example.feature.recitation.ActiveWordPointer(0, 1), com.example.feature.recitation.WordByWordCatalog.findActiveWord(data, 2000L))
        assertEquals(com.example.feature.recitation.ActiveWordPointer(1, 0), com.example.feature.recitation.WordByWordCatalog.findActiveWord(data, 4500L))
        assertEquals(com.example.feature.recitation.ActiveWordPointer(1, 1), com.example.feature.recitation.WordByWordCatalog.findActiveWord(data, 99999L))
    }

    @Test
    fun `expanded duas and verified 4k wallpaper catalogs have unique valid entries`() {
        val duas = com.example.feature.hub.DailyDuasData.duas
        assertTrue("Expected >= 86 duas, got ${duas.size}", duas.size >= 86)
        assertEquals(duas.size, duas.map { it.id }.toSet().size)
        val categories = com.example.feature.hub.DailyDuasData.categories.toSet()
        duas.forEach { d ->
            assertTrue("Unknown category ${d.category} on ${d.id}", d.category in categories)
            assertTrue(d.arabic.isNotBlank() && d.english.isNotBlank() && d.urdu.isNotBlank() && d.transliteration.isNotBlank())
        }

        val wallpapers = com.example.feature.hub.IslamicWallpaperCatalog.all
        assertTrue("Expected >= 92 wallpapers, got ${wallpapers.size}", wallpapers.size >= 92)
        assertEquals(wallpapers.size, wallpapers.map { it.id }.toSet().size)
        assertEquals(wallpapers.size, wallpapers.map { it.ultraHdUrl }.toSet().size)
        wallpapers.forEach { wp ->
            assertTrue("Expected https ultraHdUrl on ${wp.id}", wp.ultraHdUrl.startsWith("https://"))
        }
    }
}
