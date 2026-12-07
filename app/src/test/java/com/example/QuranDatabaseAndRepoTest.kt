package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.QuranFontSize
import com.example.data.prefs.ReadingMode
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.TimeFormatSetting
import com.example.data.prefs.UserSettings
import com.example.data.quran.CatalogRepository
import com.example.data.quran.QuranDatabase
import com.example.data.quran.QuranRepository
import com.example.data.user.DownloadEntity
import com.example.data.user.DownloadKind
import com.example.data.user.DownloadStatus
import com.example.data.user.DownloadedTranslationAyahEntity
import com.example.data.user.UserDatabase
import com.example.data.user.UserRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuranDatabaseAndRepoTest {

    private lateinit var context: Context
    private lateinit var quranDb: QuranDatabase
    private lateinit var userDb: UserDatabase
    private lateinit var quranRepo: QuranRepository
    private lateinit var userRepo: UserRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        quranDb = QuranDatabase.create(context)
        userDb = Room.inMemoryDatabaseBuilder(context, UserDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        quranRepo = QuranRepository(context, quranDb, userDb)
        userRepo = UserRepository(userDb)
    }

    @After
    fun tearDown() {
        userDb.close()
        quranDb.close()
    }

    @Test
    fun `prebuilt quran database passes room schema and integrity counts`() = runTest {
        assertTrue("Expected 114 surahs, 6236 ayahs, 604 pages", quranRepo.verifyIntegrity())

        val surahs = quranRepo.getAllSurahs()
        assertEquals(114, surahs.size)
        assertEquals("Al-Faatiha", surahs.first().nameTransliteration)
        assertEquals("An-Naas", surahs.last().nameTransliteration)

        val ayatAlKursi = quranRepo.getAyahBySurahAndNumber(2, 255)
        assertNotNull(ayatAlKursi)
        assertEquals(42, ayatAlKursi!!.page)

        val translation = quranRepo.getTranslationText("en.sahih", ayatAlKursi.globalIndex)
        assertNotNull(translation)
        assertTrue(translation!!.contains("Living", ignoreCase = true))

        assertTrue(quranRepo.pageAssetExists(1))
        assertTrue(quranRepo.pageAssetExists(604))
        assertTrue(quranRepo.getBoxesForPage(1).isNotEmpty())
        assertTrue(quranRepo.getBoxesForPage(2).isNotEmpty())
    }

    @Test
    fun `arabic fts search reference lookup and translation search return expected ayahs`() = runTest {
        val noHarakatHits = quranRepo.searchArabic("الرحمن", "en.sahih", limit = 20, offset = 0)
        val withHarakatHits = quranRepo.searchArabic("الرَّحْمَٰنِ", "en.sahih", limit = 20, offset = 0)
        assertTrue(noHarakatHits.isNotEmpty())
        assertEquals(noHarakatHits.map { it.globalIndex }, withHarakatHits.map { it.globalIndex })

        val refHits = quranRepo.searchArabic("2:255", "en.sahih", limit = 10, offset = 0)
        assertEquals(1, refHits.size)
        assertEquals(2, refHits.first().surahId)
        assertEquals(255, refHits.first().number)

        val translationHits = quranRepo.searchTranslation("Kursi", "en.sahih", limit = 20, offset = 0)
        assertTrue(translationHits.any { it.surahId == 2 && it.number == 255 })

        val cities = quranRepo.searchCities("Kashmir")
        assertTrue(cities.any { it.name.contains("Kashmir", ignoreCase = true) })
    }

    @Test
    fun `catalog repository parses bundled reciters and translations`() {
        val catalog = CatalogRepository(context)
        val reciters = catalog.getReciters()
        assertTrue("Expected at least 12 reciters, got ${reciters.size}", reciters.size >= 12)
        assertTrue(reciters.any { it.id == "alafasy" })
        assertTrue(reciters.any { it.id == "dosari" })

        val translations = catalog.getTranslations()
        assertTrue(translations.any { it.id == "en.sahih" && it.bundled })
        val tafsirs = catalog.getTafsirs()
        assertTrue("Expected comprehensive tafsir editions, got ${tafsirs.size}", tafsirs.size >= 5)
        assertTrue(tafsirs.any { it.id == "en.ibnkathir" })
        assertTrue(tafsirs.any { it.id == "ar.saadi" })
    }

    @Test
    fun `user repository bookmarks notes progress and backup round trip`() = runTest {
        assertTrue(userRepo.togglePageBookmark(page = 42, surahId = 2))
        assertTrue(userRepo.isPageBookmarked(42))
        assertFalse(userRepo.togglePageBookmark(page = 42, surahId = 2))
        assertFalse(userRepo.isPageBookmarked(42))

        assertTrue(userRepo.toggleAyahBookmark(ayahGlobalIndex = 262, page = 42, surahId = 2, ayahNumber = 255))
        assertTrue(userRepo.isAyahBookmarked(262))

        userRepo.saveNote(ayahGlobalIndex = 262, surahId = 2, ayahNumber = 255, text = "Ayat al-Kursi reflection")
        assertEquals("Ayat al-Kursi reflection", userRepo.getNoteForAyah(262)?.text)

        userRepo.saveProgress(ayahGlobalIndex = 262, page = 42, surahId = 2)
        assertEquals(42, userRepo.getProgress()?.lastPage)

        val settings = UserSettings(
            language = "ar",
            themeMode = ThemeMode.DARK,
            fontSize = QuranFontSize.LARGE,
            readingMode = ReadingMode.TEXT,
            selectedReciterId = "husary",
            playbackSpeed = 1.25f,
            selectedTranslationId = "en.pickthall",
            selectedTafsirId = "ar.muyassar",
            calculationMethod = "UMM_AL_QURA",
            asrMethod = "HANAFI",
            timeFormat = TimeFormatSetting.H24,
            prayerNotificationsEnabled = true,
            enabledPrayerAlerts = setOf("FAJR", "MAGHRIB"),
            selectedCityId = 42,
            selectedCityName = "Makkah",
            selectedLat = 21.3891,
            selectedLon = 39.8579,
            selectedTimezone = "Asia/Riyadh"
        )
        val backupJson = userRepo.exportBackupJson(settings)

        val restoredDb = Room.inMemoryDatabaseBuilder(context, UserDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val restoredRepo = UserRepository(restoredDb)
            val prefs = AppPreferences(context)
            val importedCount = restoredRepo.importBackupJson(backupJson, prefs)
            assertTrue(importedCount >= 3)
            assertTrue(restoredRepo.isAyahBookmarked(262))
            assertEquals("Ayat al-Kursi reflection", restoredRepo.getNoteForAyah(262)?.text)
            assertEquals(42, restoredRepo.observeProgress().first()?.lastPage)

            val restoredSettings = prefs.settings.first()
            assertEquals("ar", restoredSettings.language)
            assertEquals(ThemeMode.DARK, restoredSettings.themeMode)
            assertEquals("en.pickthall", restoredSettings.selectedTranslationId)
            assertEquals("HANAFI", restoredSettings.asrMethod)
            assertEquals(setOf("FAJR", "MAGHRIB"), restoredSettings.enabledPrayerAlerts)
            assertEquals("Makkah", restoredSettings.selectedCityName)
        } finally {
            restoredDb.close()
        }
    }

    @Test
    fun `offline search hydrates downloaded translations searches tafsir and finds nearest city`() = runTest {
        userDb.downloadDao().upsert(
            DownloadEntity(
                kind = DownloadKind.TAFSIR.name,
                packId = "en.ibnkathir",
                title = "Ibn Kathir (en)",
                path = "db:en.ibnkathir",
                sizeBytes = 1024L,
                sha256 = "ok",
                status = DownloadStatus.COMPLETED.name,
                progressPercent = 100
            )
        )
        userDb.downloadDao().insertTranslationAyahs(
            listOf(
                DownloadedTranslationAyahEntity("en.pickthall", 262, "Allah! There is no Deity save Him, the Alive, the Eternal."),
                DownloadedTranslationAyahEntity("en.ibnkathir", 262, "This is Ayat Al-Kursi which affirms Allah's eternal sovereignty.")
            )
        )

        val arabicRefHydrated = quranRepo.searchArabic("2:255", "en.pickthall", limit = 10, offset = 0)
        assertEquals(1, arabicRefHydrated.size)
        assertTrue(arabicRefHydrated.first().translationText?.contains("Eternal") == true)

        assertTrue(quranRepo.hasCompletedTafsirDownloads())
        val tafsirHits = quranRepo.searchTafsir("sovereignty", "en.ibnkathir", limit = 10, offset = 0)
        assertEquals(1, tafsirHits.size)
        assertEquals(2, tafsirHits.first().surahId)
        assertEquals(255, tafsirHits.first().number)

        val nearestSrinagar = quranRepo.findNearestCity(34.09, 74.80)
        assertNotNull(nearestSrinagar)
    }
}
