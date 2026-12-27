package com.example.data.user

import com.example.data.prefs.AppPreferences
import com.example.data.prefs.QuranFontSize
import com.example.data.prefs.ReadingMode
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.TimeFormatSetting
import com.example.data.prefs.UiStyle
import com.example.data.prefs.UserSettings
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

data class BackupSummary(
    val bookmarkCount: Int,
    val noteCount: Int,
    val hasReadingProgress: Boolean,
    val favoriteWallpapersCount: Int,
    val qadaTotalCount: Int
)

class UserRepository(private val db: UserDatabase) {
    fun observeBookmarks(): Flow<List<BookmarkEntity>> = db.bookmarkDao().observeAll()
    fun observeNotes(): Flow<List<NoteEntity>> = db.noteDao().observeAll()
    fun observeProgress(): Flow<ProgressEntity?> = db.progressDao().observe()
    fun observePageBookmarked(page: Int): Flow<Boolean> = db.bookmarkDao().observePageBookmarked(page)

    suspend fun getProgress(): ProgressEntity? = db.progressDao().get()

    suspend fun saveProgress(ayahGlobalIndex: Int, page: Int, surahId: Int) {
        db.progressDao().save(
            ProgressEntity(
                id = 1,
                lastAyahGlobalIndex = ayahGlobalIndex,
                lastPage = page,
                lastSurahId = surahId,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun isPageBookmarked(page: Int): Boolean = db.bookmarkDao().getPageBookmark(page) != null

    suspend fun isAyahBookmarked(ayahGlobalIndex: Int): Boolean =
        db.bookmarkDao().getAyahBookmark(ayahGlobalIndex) != null

    /** Returns true if bookmark was added, false if removed. */
    suspend fun togglePageBookmark(page: Int, surahId: Int): Boolean {
        val existing = db.bookmarkDao().getPageBookmark(page)
        return if (existing != null) {
            db.bookmarkDao().deleteById(existing.id)
            false
        } else {
            db.bookmarkDao().insert(
                BookmarkEntity(
                    ayahGlobalIndex = null,
                    page = page,
                    surahId = surahId,
                    ayahNumber = null
                )
            )
            true
        }
    }

    /** Returns true if bookmark was added, false if removed. */
    suspend fun toggleAyahBookmark(ayahGlobalIndex: Int, page: Int, surahId: Int, ayahNumber: Int): Boolean {
        val existing = db.bookmarkDao().getAyahBookmark(ayahGlobalIndex)
        return if (existing != null) {
            db.bookmarkDao().deleteById(existing.id)
            false
        } else {
            db.bookmarkDao().insert(
                BookmarkEntity(
                    ayahGlobalIndex = ayahGlobalIndex,
                    page = page,
                    surahId = surahId,
                    ayahNumber = ayahNumber
                )
            )
            true
        }
    }

    suspend fun deleteBookmark(bookmark: BookmarkEntity) {
        db.bookmarkDao().deleteById(bookmark.id)
    }

    suspend fun restoreBookmark(bookmark: BookmarkEntity) {
        db.bookmarkDao().insert(bookmark.copy(id = 0))
    }

    suspend fun getNoteForAyah(ayahGlobalIndex: Int): NoteEntity? = db.noteDao().getByAyah(ayahGlobalIndex)

    suspend fun saveNote(ayahGlobalIndex: Int, surahId: Int, ayahNumber: Int, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            db.noteDao().deleteByAyah(ayahGlobalIndex)
            return
        }
        val existing = db.noteDao().getByAyah(ayahGlobalIndex)
        val now = System.currentTimeMillis()
        db.noteDao().upsert(
            NoteEntity(
                id = existing?.id ?: 0,
                ayahGlobalIndex = ayahGlobalIndex,
                surahId = surahId,
                ayahNumber = ayahNumber,
                text = trimmed,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
        )
    }

    suspend fun deleteNoteByAyah(ayahGlobalIndex: Int) {
        db.noteDao().deleteByAyah(ayahGlobalIndex)
    }

    suspend fun getBackupSummary(settings: UserSettings): BackupSummary {
        val bookmarks = db.bookmarkDao().getAll()
        val notes = db.noteDao().getAll()
        val progress = db.progressDao().get()
        val qadaSum = settings.qadaFajr + settings.qadaDhuhr + settings.qadaAsr +
            settings.qadaMaghrib + settings.qadaIsha + settings.qadaWitr + settings.qadaFasts
        return BackupSummary(
            bookmarkCount = bookmarks.size,
            noteCount = notes.size,
            hasReadingProgress = progress != null,
            favoriteWallpapersCount = settings.favoriteWallpaperIds.size,
            qadaTotalCount = qadaSum
        )
    }

    suspend fun exportBackupJson(settings: UserSettings? = null): String {
        val bookmarks = db.bookmarkDao().getAll()
        val notes = db.noteDao().getAll()
        val progress = db.progressDao().get()
        return buildBackupJson(bookmarks, notes, progress, settings)
    }

    suspend fun importBackupJson(jsonText: String, preferences: AppPreferences? = null): Int {
        val root = JSONObject(jsonText)
        var importedCount = 0

        val bmArray = root.optJSONArray("bookmarks")
        if (bmArray != null) {
            for (i in 0 until bmArray.length()) {
                val obj = bmArray.getJSONObject(i)
                val ayahGlobal = if (obj.has("ayahGlobalIndex")) obj.getInt("ayahGlobalIndex") else null
                val ayahNum = if (obj.has("ayahNumber")) obj.getInt("ayahNumber") else null
                val page = obj.getInt("page")
                val surahId = obj.getInt("surahId")
                val createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                if (ayahGlobal != null) {
                    if (db.bookmarkDao().getAyahBookmark(ayahGlobal) == null) {
                        db.bookmarkDao().insert(
                            BookmarkEntity(
                                ayahGlobalIndex = ayahGlobal,
                                page = page,
                                surahId = surahId,
                                ayahNumber = ayahNum,
                                createdAt = createdAt
                            )
                        )
                        importedCount++
                    }
                } else if (db.bookmarkDao().getPageBookmark(page) == null) {
                    db.bookmarkDao().insert(
                        BookmarkEntity(
                            ayahGlobalIndex = null,
                            page = page,
                            surahId = surahId,
                            ayahNumber = null,
                            createdAt = createdAt
                        )
                    )
                    importedCount++
                }
            }
        }

        val noteArray = root.optJSONArray("notes")
        if (noteArray != null) {
            for (i in 0 until noteArray.length()) {
                val obj = noteArray.getJSONObject(i)
                val ayahGlobal = obj.getInt("ayahGlobalIndex")
                val text = obj.getString("text")
                if (text.isNotBlank()) {
                    saveNote(
                        ayahGlobalIndex = ayahGlobal,
                        surahId = obj.getInt("surahId"),
                        ayahNumber = obj.getInt("ayahNumber"),
                        text = text
                    )
                    importedCount++
                }
            }
        }

        val progressObj = root.optJSONObject("progress")
        if (progressObj != null) {
            saveProgress(
                ayahGlobalIndex = progressObj.getInt("lastAyahGlobalIndex"),
                page = progressObj.getInt("lastPage"),
                surahId = progressObj.getInt("lastSurahId")
            )
            importedCount++
        }

        val settingsObj = root.optJSONObject("settings")
        if (settingsObj != null && preferences != null) {
            val restored = parseSettingsFromJson(settingsObj)
            preferences.restoreFromBackupSettings(restored)
            importedCount++
        }
        return importedCount
    }

    companion object {
        internal fun buildBackupJson(
            bookmarks: List<BookmarkEntity>,
            notes: List<NoteEntity>,
            progress: ProgressEntity?,
            settings: UserSettings?
        ): String {
            val root = JSONObject()
            root.put("schemaVersion", 3)
            root.put("exportedAt", System.currentTimeMillis())

            val bmArray = JSONArray()
            bookmarks.forEach { b ->
                bmArray.put(JSONObject().apply {
                    if (b.ayahGlobalIndex != null) put("ayahGlobalIndex", b.ayahGlobalIndex)
                    put("page", b.page)
                    put("surahId", b.surahId)
                    if (b.ayahNumber != null) put("ayahNumber", b.ayahNumber)
                    put("createdAt", b.createdAt)
                })
            }
            root.put("bookmarks", bmArray)

            val noteArray = JSONArray()
            notes.forEach { n ->
                noteArray.put(JSONObject().apply {
                    put("ayahGlobalIndex", n.ayahGlobalIndex)
                    put("surahId", n.surahId)
                    put("ayahNumber", n.ayahNumber)
                    put("text", n.text)
                    put("createdAt", n.createdAt)
                    put("updatedAt", n.updatedAt)
                })
            }
            root.put("notes", noteArray)

            if (progress != null) {
                root.put("progress", JSONObject().apply {
                    put("lastAyahGlobalIndex", progress.lastAyahGlobalIndex)
                    put("lastPage", progress.lastPage)
                    put("lastSurahId", progress.lastSurahId)
                    put("updatedAt", progress.updatedAt)
                })
            }

            if (settings != null) {
                root.put("settings", JSONObject().apply {
                    put("language", settings.language)
                    put("themeMode", settings.themeMode.name)
                    put("uiStyle", settings.uiStyle.name)
                    put("fontSize", settings.fontSize.name)
                    put("readingMode", settings.readingMode.name)
                    put("arabicScript", settings.arabicScript.name)
                    put("twoPageLandscape", settings.twoPageLandscape)
                    put("nightMode", settings.nightMode)
                    put("keepScreenOn", settings.keepScreenOn)
                    put("selectedReciterId", settings.selectedReciterId)
                    put("autoPlay", settings.autoPlay)
                    put("playbackSpeed", settings.playbackSpeed.toDouble())
                    put("followAudioInReader", settings.followAudioInReader)
                    put("allowMobileDataDownloads", settings.allowMobileDataDownloads)
                    put("selectedTranslationId", settings.selectedTranslationId)
                    put("selectedTafsirId", settings.selectedTafsirId)
                    put("showTranslationInTextMode", settings.showTranslationInTextMode)
                    put("calculationMethod", settings.calculationMethod)
                    put("asrMethod", settings.asrMethod)
                    put("timeFormat", settings.timeFormat.name)
                    put("prayerNotificationsEnabled", settings.prayerNotificationsEnabled)
                    put("enabledPrayerAlerts", JSONArray(settings.enabledPrayerAlerts.toList()))
                    put("notificationsEnabled", settings.notificationsEnabled)
                    put("selectedCityId", settings.selectedCityId)
                    put("selectedCityName", settings.selectedCityName)
                    put("selectedLat", settings.selectedLat)
                    put("selectedLon", settings.selectedLon)
                    put("selectedTimezone", settings.selectedTimezone)
                    put("usingDeviceLocation", settings.usingDeviceLocation)
                    put("dailyPageGoal", settings.dailyPageGoal)
                    put("khatamTargetDays", settings.khatamTargetDays)
                    put("pagesReadToday", settings.pagesReadToday)
                    put("lastReadDateKey", settings.lastReadDateKey)
                    put("readingStreakDays", settings.readingStreakDays)
                    put("hifzHideText", settings.hifzHideText)
                    put("showTajweedHints", settings.showTajweedHints)
                    put("tasbihCount", settings.tasbihCount)
                    put("tasbihTarget", settings.tasbihTarget)
                    put("tasbihPresetIndex", settings.tasbihPresetIndex)
                    put("hapticsEnabled", settings.hapticsEnabled)
                    put("qadaFajr", settings.qadaFajr)
                    put("qadaDhuhr", settings.qadaDhuhr)
                    put("qadaAsr", settings.qadaAsr)
                    put("qadaMaghrib", settings.qadaMaghrib)
                    put("qadaIsha", settings.qadaIsha)
                    put("qadaWitr", settings.qadaWitr)
                    put("qadaFasts", settings.qadaFasts)
                    put("useSimpleQuickIcons", settings.useSimpleQuickIcons)
                    put("duaShowTransliteration", settings.duaShowTransliteration)
                    put("duaShowUrdu", settings.duaShowUrdu)
                    put("favoriteWallpaperIds", JSONArray(settings.favoriteWallpaperIds.toList()))
                    put("adhkarReminderEnabled", settings.adhkarReminderEnabled)
                })
            }
            return root.toString(2)
        }

        internal fun parseSettingsFromJson(obj: JSONObject, defaults: UserSettings = UserSettings()): UserSettings {
            val alertsArr = obj.optJSONArray("enabledPrayerAlerts")
            val alertsSet = if (alertsArr != null) {
                buildSet {
                    for (i in 0 until alertsArr.length()) {
                        val s = alertsArr.optString(i, "")
                        if (s.isNotBlank()) add(s)
                    }
                }
            } else {
                defaults.enabledPrayerAlerts
            }
            val favWallsArr = obj.optJSONArray("favoriteWallpaperIds")
            val favWallsSet = if (favWallsArr != null) {
                buildSet {
                    for (i in 0 until favWallsArr.length()) {
                        val id = favWallsArr.optString(i, "")
                        if (id.isNotBlank()) add(id)
                    }
                }
            } else {
                defaults.favoriteWallpaperIds
            }
            return defaults.copy(
                language = obj.optString("language", defaults.language),
                themeMode = runCatching { ThemeMode.valueOf(obj.optString("themeMode", defaults.themeMode.name)) }.getOrDefault(defaults.themeMode),
                uiStyle = runCatching { UiStyle.valueOf(obj.optString("uiStyle", defaults.uiStyle.name)) }.getOrDefault(defaults.uiStyle),
                fontSize = runCatching { QuranFontSize.valueOf(obj.optString("fontSize", defaults.fontSize.name)) }.getOrDefault(defaults.fontSize),
                readingMode = runCatching { ReadingMode.valueOf(obj.optString("readingMode", defaults.readingMode.name)) }.getOrDefault(defaults.readingMode),
                arabicScript = runCatching { com.example.data.prefs.ArabicScript.valueOf(obj.optString("arabicScript", defaults.arabicScript.name)) }.getOrDefault(defaults.arabicScript),
                twoPageLandscape = obj.optBoolean("twoPageLandscape", defaults.twoPageLandscape),
                nightMode = obj.optBoolean("nightMode", defaults.nightMode),
                keepScreenOn = obj.optBoolean("keepScreenOn", defaults.keepScreenOn),
                selectedReciterId = obj.optString("selectedReciterId", defaults.selectedReciterId),
                autoPlay = obj.optBoolean("autoPlay", defaults.autoPlay),
                playbackSpeed = obj.optDouble("playbackSpeed", defaults.playbackSpeed.toDouble()).toFloat().coerceIn(0.5f, 2.0f),
                followAudioInReader = obj.optBoolean("followAudioInReader", defaults.followAudioInReader),
                allowMobileDataDownloads = obj.optBoolean("allowMobileDataDownloads", defaults.allowMobileDataDownloads),
                selectedTranslationId = obj.optString("selectedTranslationId", defaults.selectedTranslationId),
                selectedTafsirId = obj.optString("selectedTafsirId", defaults.selectedTafsirId),
                showTranslationInTextMode = obj.optBoolean("showTranslationInTextMode", defaults.showTranslationInTextMode),
                calculationMethod = obj.optString("calculationMethod", defaults.calculationMethod),
                asrMethod = obj.optString("asrMethod", defaults.asrMethod),
                timeFormat = runCatching { TimeFormatSetting.valueOf(obj.optString("timeFormat", defaults.timeFormat.name)) }.getOrDefault(defaults.timeFormat),
                prayerNotificationsEnabled = obj.optBoolean("prayerNotificationsEnabled", defaults.prayerNotificationsEnabled),
                enabledPrayerAlerts = alertsSet,
                notificationsEnabled = obj.optBoolean("notificationsEnabled", defaults.notificationsEnabled),
                selectedCityId = obj.optInt("selectedCityId", defaults.selectedCityId),
                selectedCityName = obj.optString("selectedCityName", defaults.selectedCityName),
                selectedLat = obj.optDouble("selectedLat", defaults.selectedLat),
                selectedLon = obj.optDouble("selectedLon", defaults.selectedLon),
                selectedTimezone = obj.optString("selectedTimezone", defaults.selectedTimezone),
                usingDeviceLocation = obj.optBoolean("usingDeviceLocation", defaults.usingDeviceLocation),
                dailyPageGoal = obj.optInt("dailyPageGoal", defaults.dailyPageGoal).coerceIn(1, 50),
                khatamTargetDays = obj.optInt("khatamTargetDays", defaults.khatamTargetDays).coerceIn(7, 365),
                pagesReadToday = obj.optInt("pagesReadToday", defaults.pagesReadToday).coerceAtLeast(0),
                lastReadDateKey = obj.optString("lastReadDateKey", defaults.lastReadDateKey),
                readingStreakDays = obj.optInt("readingStreakDays", defaults.readingStreakDays).coerceAtLeast(0),
                hifzHideText = obj.optBoolean("hifzHideText", defaults.hifzHideText),
                showTajweedHints = obj.optBoolean("showTajweedHints", defaults.showTajweedHints),
                tasbihCount = obj.optInt("tasbihCount", defaults.tasbihCount).coerceAtLeast(0),
                tasbihTarget = obj.optInt("tasbihTarget", defaults.tasbihTarget).coerceIn(1, 10000),
                tasbihPresetIndex = obj.optInt("tasbihPresetIndex", defaults.tasbihPresetIndex).coerceAtLeast(0),
                hapticsEnabled = obj.optBoolean("hapticsEnabled", defaults.hapticsEnabled),
                qadaFajr = obj.optInt("qadaFajr", defaults.qadaFajr).coerceAtLeast(0),
                qadaDhuhr = obj.optInt("qadaDhuhr", defaults.qadaDhuhr).coerceAtLeast(0),
                qadaAsr = obj.optInt("qadaAsr", defaults.qadaAsr).coerceAtLeast(0),
                qadaMaghrib = obj.optInt("qadaMaghrib", defaults.qadaMaghrib).coerceAtLeast(0),
                qadaIsha = obj.optInt("qadaIsha", defaults.qadaIsha).coerceAtLeast(0),
                qadaWitr = obj.optInt("qadaWitr", defaults.qadaWitr).coerceAtLeast(0),
                qadaFasts = obj.optInt("qadaFasts", defaults.qadaFasts).coerceAtLeast(0),
                useSimpleQuickIcons = obj.optBoolean("useSimpleQuickIcons", defaults.useSimpleQuickIcons),
                duaShowTransliteration = obj.optBoolean("duaShowTransliteration", defaults.duaShowTransliteration),
                duaShowUrdu = obj.optBoolean("duaShowUrdu", defaults.duaShowUrdu),
                favoriteWallpaperIds = favWallsSet,
                adhkarReminderEnabled = obj.optBoolean("adhkarReminderEnabled", defaults.adhkarReminderEnabled)
            )
        }
    }
}
