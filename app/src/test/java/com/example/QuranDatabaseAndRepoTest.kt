package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.quran.CatalogRepository
import com.example.data.quran.QuranDatabase
import com.example.data.quran.QuranRepository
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

        val backupJson = userRepo.exportBackupJson()

        val restoredDb = Room.inMemoryDatabaseBuilder(context, UserDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val restoredRepo = UserRepository(restoredDb)
            val importedCount = restoredRepo.importBackupJson(backupJson)
            assertTrue(importedCount >= 2)
            assertTrue(restoredRepo.isAyahBookmarked(262))
            assertEquals("Ayat al-Kursi reflection", restoredRepo.getNoteForAyah(262)?.text)
            assertEquals(42, restoredRepo.observeProgress().first()?.lastPage)
        } finally {
            restoredDb.close()
        }
    }
}
