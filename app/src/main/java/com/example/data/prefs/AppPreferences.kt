package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "quran_prefs")

enum class ThemeMode { LIGHT, PURE_WHITE, DARK, RAIN_GLASS, DAY_NIGHT, SYSTEM }
enum class UiStyle { CLASSIC, SOFT_NEUMORPHIC }
enum class UnifiedTheme(val id: String) {
    OFF_WHITE("off_white"),
    PURE_WHITE("pure_white"),
    SOFT_NEUMORPHIC("soft_neumorphic"),
    RAIN_GLASS("rain_glass"),
    DAY_NIGHT("day_night"),
    DARK("dark")
}
enum class QuranFontSize(val arabicSp: Int, val translationSp: Int) {
    SMALL(26, 14),
    MEDIUM(30, 16),
    LARGE(35, 18),
    EXTRA_LARGE(40, 20)
}
enum class ReadingMode { MUSHAF, TEXT }
enum class ArabicScript(val id: String) { INDOPAK("indopak"), IMLAEI("imlaei"), UTHMANI("uthmani") }
enum class TimeFormatSetting { SYSTEM, H12, H24 }

data class UserSettings(
    val onboardingCompleted: Boolean = false,
    val language: String = "en",
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val uiStyle: UiStyle = UiStyle.CLASSIC,
    val fontSize: QuranFontSize = QuranFontSize.MEDIUM,
    val readingMode: ReadingMode = ReadingMode.MUSHAF,
    val arabicScript: ArabicScript = ArabicScript.INDOPAK,
    val twoPageLandscape: Boolean = false,
    val indopakPromptHandled: Boolean = false,
    val nightMode: Boolean = false,
    val keepScreenOn: Boolean = true,
    val selectedReciterId: String = "alafasy",
    val autoPlay: Boolean = true,
    val playbackSpeed: Float = 1.0f,
    val followAudioInReader: Boolean = true,
    val allowMobileDataDownloads: Boolean = true,
    val selectedTranslationId: String = "en.sahih",
    val selectedTafsirId: String = "en.ibnkathir",
    val showTranslationInTextMode: Boolean = true,
    val calculationMethod: String = "KARACHI",
    val asrMethod: String = "STANDARD",
    val timeFormat: TimeFormatSetting = TimeFormatSetting.SYSTEM,
    val prayerNotificationsEnabled: Boolean = false,
    val enabledPrayerAlerts: Set<String> = setOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA"),
    val notificationsEnabled: Boolean = true,
    val selectedCityId: Int = 9990001,
    val selectedCityName: String = "Kashmir",
    val selectedLat: Double = 34.0837,
    val selectedLon: Double = 74.7973,
    val selectedTimezone: String = "Asia/Kolkata",
    val usingDeviceLocation: Boolean = false,
    val dailyPageGoal: Int = 4,
    val khatamTargetDays: Int = 30,
    val pagesReadToday: Int = 0,
    val lastReadDateKey: String = "",
    val readingStreakDays: Int = 0,
    val hifzHideText: Boolean = false,
    val showTajweedHints: Boolean = false,
    val tasbihCount: Int = 0,
    val tasbihTarget: Int = 33,
    val tasbihPresetIndex: Int = 0,
    val hapticsEnabled: Boolean = true,
    val qadaFajr: Int = 0,
    val qadaDhuhr: Int = 0,
    val qadaAsr: Int = 0,
    val qadaMaghrib: Int = 0,
    val qadaIsha: Int = 0,
    val qadaWitr: Int = 0,
    val qadaFasts: Int = 0,
    val useSimpleQuickIcons: Boolean = false,
    val duaShowTransliteration: Boolean = true,
    val duaShowUrdu: Boolean = true,
    val favoriteWallpaperIds: Set<String> = emptySet(),
    val adhkarChecklistDate: String = "",
    val adhkarProgressRaw: String = "",
    val adhkarReminderEnabled: Boolean = false
) {
    fun resolveUnifiedTheme(isSystemDark: Boolean = false): UnifiedTheme = when (themeMode) {
        ThemeMode.PURE_WHITE -> UnifiedTheme.PURE_WHITE
        ThemeMode.RAIN_GLASS -> UnifiedTheme.RAIN_GLASS
        ThemeMode.DAY_NIGHT -> UnifiedTheme.DAY_NIGHT
        ThemeMode.DARK -> UnifiedTheme.DARK
        ThemeMode.SYSTEM -> if (isSystemDark) UnifiedTheme.DARK else UnifiedTheme.OFF_WHITE
        ThemeMode.LIGHT -> if (uiStyle == UiStyle.SOFT_NEUMORPHIC) UnifiedTheme.SOFT_NEUMORPHIC else UnifiedTheme.OFF_WHITE
    }
}

class AppPreferences(private val context: Context) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val UI_STYLE = stringPreferencesKey("ui_style")
        val FONT_SIZE = stringPreferencesKey("font_size")
        val READING_MODE = stringPreferencesKey("reading_mode")
        val ARABIC_SCRIPT = stringPreferencesKey("arabic_script")
        val TWO_PAGE_LANDSCAPE = booleanPreferencesKey("two_page_landscape")
        val INDOPAK_PROMPT_HANDLED = booleanPreferencesKey("indopak_prompt_handled")
        val NIGHT_MODE = booleanPreferencesKey("night_mode")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val RECITER_ID = stringPreferencesKey("reciter_id")
        val AUTO_PLAY = booleanPreferencesKey("auto_play")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val FOLLOW_AUDIO = booleanPreferencesKey("follow_audio")
        val ALLOW_MOBILE_DATA = booleanPreferencesKey("allow_mobile_data")
        val TRANSLATION_ID = stringPreferencesKey("translation_id")
        val TAFSIR_ID = stringPreferencesKey("tafsir_id")
        val SHOW_TRANSLATION = booleanPreferencesKey("show_translation")
        val CALC_METHOD = stringPreferencesKey("calc_method")
        val ASR_METHOD = stringPreferencesKey("asr_method")
        val TIME_FORMAT = stringPreferencesKey("time_format")
        val PRAYER_NOTIFS = booleanPreferencesKey("prayer_notifs")
        val ENABLED_PRAYERS = stringSetPreferencesKey("enabled_prayers")
        val NOTIFICATIONS = booleanPreferencesKey("notifications")
        val CITY_ID = intPreferencesKey("city_id")
        val CITY_NAME = stringPreferencesKey("city_name")
        val LAT = doublePreferencesKey("lat")
        val LON = doublePreferencesKey("lon")
        val TIMEZONE = stringPreferencesKey("timezone")
        val USING_DEVICE_LOCATION = booleanPreferencesKey("using_device_location")
        val DAILY_PAGE_GOAL = intPreferencesKey("daily_page_goal")
        val KHATAM_TARGET_DAYS = intPreferencesKey("khatam_target_days")
        val PAGES_READ_TODAY = intPreferencesKey("pages_read_today")
        val LAST_READ_DATE_KEY = stringPreferencesKey("last_read_date_key")
        val READING_STREAK_DAYS = intPreferencesKey("reading_streak_days")
        val HIFZ_HIDE_TEXT = booleanPreferencesKey("hifz_hide_text")
        val SHOW_TAJWEED_HINTS = booleanPreferencesKey("show_tajweed_hints")
        val TASBIH_COUNT = intPreferencesKey("tasbih_count")
        val TASBIH_TARGET = intPreferencesKey("tasbih_target")
        val TASBIH_PRESET_INDEX = intPreferencesKey("tasbih_preset_index")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val QADA_FAJR = intPreferencesKey("qada_fajr")
        val QADA_DHUHR = intPreferencesKey("qada_dhuhr")
        val QADA_ASR = intPreferencesKey("qada_asr")
        val QADA_MAGHRIB = intPreferencesKey("qada_maghrib")
        val QADA_ISHA = intPreferencesKey("qada_isha")
        val QADA_WITR = intPreferencesKey("qada_witr")
        val QADA_FASTS = intPreferencesKey("qada_fasts")
        val USE_SIMPLE_QUICK_ICONS = booleanPreferencesKey("use_simple_quick_icons")
        val DUA_SHOW_TRANSLIT = booleanPreferencesKey("dua_show_transliteration")
        val DUA_SHOW_URDU = booleanPreferencesKey("dua_show_urdu")
        val FAVORITE_WALLPAPERS = stringSetPreferencesKey("favorite_wallpaper_ids")
        val ADHKAR_DATE = stringPreferencesKey("adhkar_checklist_date")
        val ADHKAR_PROGRESS = stringPreferencesKey("adhkar_progress_raw")
        val ADHKAR_REMINDER_ENABLED = booleanPreferencesKey("adhkar_reminder_enabled")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val rawTheme = prefs[Keys.THEME_MODE] ?: "LIGHT"
        val resolvedTheme = if (rawTheme == "ELAICHI") {
            ThemeMode.LIGHT
        } else {
            runCatching { ThemeMode.valueOf(rawTheme) }.getOrDefault(ThemeMode.LIGHT)
        }
        val defaultStyle = UiStyle.CLASSIC
        val resolvedStyle = runCatching {
            UiStyle.valueOf(prefs[Keys.UI_STYLE] ?: defaultStyle.name)
        }.getOrDefault(defaultStyle)
        UserSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            language = prefs[Keys.LANGUAGE] ?: "en",
            themeMode = resolvedTheme,
            uiStyle = resolvedStyle,
            fontSize = runCatching { QuranFontSize.valueOf(prefs[Keys.FONT_SIZE] ?: "MEDIUM") }.getOrDefault(QuranFontSize.MEDIUM),
            readingMode = runCatching { ReadingMode.valueOf(prefs[Keys.READING_MODE] ?: "MUSHAF") }.getOrDefault(ReadingMode.MUSHAF),
            arabicScript = runCatching { ArabicScript.valueOf(prefs[Keys.ARABIC_SCRIPT] ?: ArabicScript.INDOPAK.name) }.getOrDefault(ArabicScript.INDOPAK),
            twoPageLandscape = prefs[Keys.TWO_PAGE_LANDSCAPE] ?: false,
            indopakPromptHandled = prefs[Keys.INDOPAK_PROMPT_HANDLED] ?: false,
            nightMode = prefs[Keys.NIGHT_MODE] ?: false,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            selectedReciterId = prefs[Keys.RECITER_ID] ?: "alafasy",
            autoPlay = prefs[Keys.AUTO_PLAY] ?: true,
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
            followAudioInReader = prefs[Keys.FOLLOW_AUDIO] ?: true,
            allowMobileDataDownloads = prefs[Keys.ALLOW_MOBILE_DATA] ?: true,
            selectedTranslationId = prefs[Keys.TRANSLATION_ID] ?: "en.sahih",
            selectedTafsirId = prefs[Keys.TAFSIR_ID] ?: "en.ibnkathir",
            showTranslationInTextMode = prefs[Keys.SHOW_TRANSLATION] ?: true,
            calculationMethod = prefs[Keys.CALC_METHOD] ?: "KARACHI",
            asrMethod = prefs[Keys.ASR_METHOD] ?: "STANDARD",
            timeFormat = runCatching { TimeFormatSetting.valueOf(prefs[Keys.TIME_FORMAT] ?: "SYSTEM") }.getOrDefault(TimeFormatSetting.SYSTEM),
            prayerNotificationsEnabled = prefs[Keys.PRAYER_NOTIFS] ?: false,
            enabledPrayerAlerts = prefs[Keys.ENABLED_PRAYERS] ?: setOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA"),
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true,
            selectedCityId = prefs[Keys.CITY_ID] ?: 9990001,
            selectedCityName = prefs[Keys.CITY_NAME] ?: "Kashmir",
            selectedLat = prefs[Keys.LAT] ?: 34.0837,
            selectedLon = prefs[Keys.LON] ?: 74.7973,
            selectedTimezone = prefs[Keys.TIMEZONE] ?: "Asia/Kolkata",
            usingDeviceLocation = prefs[Keys.USING_DEVICE_LOCATION] ?: false,
            dailyPageGoal = (prefs[Keys.DAILY_PAGE_GOAL] ?: 4).coerceIn(1, 50),
            khatamTargetDays = (prefs[Keys.KHATAM_TARGET_DAYS] ?: 30).coerceIn(7, 365),
            pagesReadToday = (prefs[Keys.PAGES_READ_TODAY] ?: 0).coerceAtLeast(0),
            lastReadDateKey = prefs[Keys.LAST_READ_DATE_KEY] ?: "",
            readingStreakDays = (prefs[Keys.READING_STREAK_DAYS] ?: 0).coerceAtLeast(0),
            hifzHideText = prefs[Keys.HIFZ_HIDE_TEXT] ?: false,
            showTajweedHints = prefs[Keys.SHOW_TAJWEED_HINTS] ?: false,
            tasbihCount = (prefs[Keys.TASBIH_COUNT] ?: 0).coerceAtLeast(0),
            tasbihTarget = (prefs[Keys.TASBIH_TARGET] ?: 33).coerceIn(1, 10000),
            tasbihPresetIndex = (prefs[Keys.TASBIH_PRESET_INDEX] ?: 0).coerceAtLeast(0),
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            qadaFajr = (prefs[Keys.QADA_FAJR] ?: 0).coerceAtLeast(0),
            qadaDhuhr = (prefs[Keys.QADA_DHUHR] ?: 0).coerceAtLeast(0),
            qadaAsr = (prefs[Keys.QADA_ASR] ?: 0).coerceAtLeast(0),
            qadaMaghrib = (prefs[Keys.QADA_MAGHRIB] ?: 0).coerceAtLeast(0),
            qadaIsha = (prefs[Keys.QADA_ISHA] ?: 0).coerceAtLeast(0),
            qadaWitr = (prefs[Keys.QADA_WITR] ?: 0).coerceAtLeast(0),
            qadaFasts = (prefs[Keys.QADA_FASTS] ?: 0).coerceAtLeast(0),
            useSimpleQuickIcons = prefs[Keys.USE_SIMPLE_QUICK_ICONS] ?: false,
            duaShowTransliteration = prefs[Keys.DUA_SHOW_TRANSLIT] ?: true,
            duaShowUrdu = prefs[Keys.DUA_SHOW_URDU] ?: true,
            favoriteWallpaperIds = prefs[Keys.FAVORITE_WALLPAPERS] ?: emptySet(),
            adhkarChecklistDate = prefs[Keys.ADHKAR_DATE] ?: "",
            adhkarProgressRaw = prefs[Keys.ADHKAR_PROGRESS] ?: "",
            adhkarReminderEnabled = prefs[Keys.ADHKAR_REMINDER_ENABLED] ?: false
        )
    }

    suspend fun setOnboardingCompleted(done: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = done }
    }

    suspend fun setLanguage(lang: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = lang }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setUiStyle(style: UiStyle) {
        context.dataStore.edit { it[Keys.UI_STYLE] = style.name }
    }

    suspend fun setUnifiedTheme(theme: UnifiedTheme) {
        context.dataStore.edit {
            when (theme) {
                UnifiedTheme.OFF_WHITE -> {
                    it[Keys.THEME_MODE] = ThemeMode.LIGHT.name
                    it[Keys.UI_STYLE] = UiStyle.CLASSIC.name
                }
                UnifiedTheme.PURE_WHITE -> {
                    it[Keys.THEME_MODE] = ThemeMode.PURE_WHITE.name
                    it[Keys.UI_STYLE] = UiStyle.CLASSIC.name
                }
                UnifiedTheme.SOFT_NEUMORPHIC -> {
                    it[Keys.THEME_MODE] = ThemeMode.LIGHT.name
                    it[Keys.UI_STYLE] = UiStyle.SOFT_NEUMORPHIC.name
                }
                UnifiedTheme.RAIN_GLASS -> {
                    it[Keys.THEME_MODE] = ThemeMode.RAIN_GLASS.name
                    it[Keys.UI_STYLE] = UiStyle.SOFT_NEUMORPHIC.name
                }
                UnifiedTheme.DAY_NIGHT -> {
                    it[Keys.THEME_MODE] = ThemeMode.DAY_NIGHT.name
                    it[Keys.UI_STYLE] = UiStyle.CLASSIC.name
                }
                UnifiedTheme.DARK -> {
                    it[Keys.THEME_MODE] = ThemeMode.DARK.name
                    it[Keys.UI_STYLE] = UiStyle.CLASSIC.name
                }
            }
        }
    }

    suspend fun setFontSize(size: QuranFontSize) {
        context.dataStore.edit { it[Keys.FONT_SIZE] = size.name }
    }

    suspend fun setReadingMode(mode: ReadingMode) {
        context.dataStore.edit { it[Keys.READING_MODE] = mode.name }
    }

    suspend fun setArabicScript(script: ArabicScript) {
        context.dataStore.edit { it[Keys.ARABIC_SCRIPT] = script.name }
    }

    suspend fun setTwoPageLandscape(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TWO_PAGE_LANDSCAPE] = enabled }
    }

    suspend fun setIndopakPromptHandled(handled: Boolean) {
        context.dataStore.edit { it[Keys.INDOPAK_PROMPT_HANDLED] = handled }
    }

    suspend fun setNightMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NIGHT_MODE] = enabled }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setReciterId(id: String) {
        context.dataStore.edit { it[Keys.RECITER_ID] = id }
    }

    suspend fun setAutoPlay(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_PLAY] = enabled }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.dataStore.edit { it[Keys.PLAYBACK_SPEED] = speed }
    }

    suspend fun setFollowAudioInReader(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FOLLOW_AUDIO] = enabled }
    }

    suspend fun setAllowMobileDataDownloads(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ALLOW_MOBILE_DATA] = enabled }
    }

    suspend fun setSelectedTranslationId(id: String) {
        context.dataStore.edit { it[Keys.TRANSLATION_ID] = id }
    }

    suspend fun setSelectedTafsirId(id: String) {
        context.dataStore.edit { it[Keys.TAFSIR_ID] = id }
    }

    suspend fun setShowTranslationInTextMode(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_TRANSLATION] = show }
    }

    suspend fun setCalculationMethod(method: String) {
        context.dataStore.edit { it[Keys.CALC_METHOD] = method }
    }

    suspend fun setAsrMethod(method: String) {
        context.dataStore.edit { it[Keys.ASR_METHOD] = method }
    }

    suspend fun setTimeFormat(format: TimeFormatSetting) {
        context.dataStore.edit { it[Keys.TIME_FORMAT] = format.name }
    }

    suspend fun setPrayerNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PRAYER_NOTIFS] = enabled }
    }

    suspend fun setEnabledPrayerAlerts(prayers: Set<String>) {
        context.dataStore.edit { it[Keys.ENABLED_PRAYERS] = prayers }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    }

    suspend fun setCity(
        cityId: Int,
        cityName: String,
        lat: Double,
        lon: Double,
        timezone: String,
        usingDeviceLocation: Boolean
    ) {
        context.dataStore.edit {
            it[Keys.CITY_ID] = cityId
            it[Keys.CITY_NAME] = cityName
            it[Keys.LAT] = lat
            it[Keys.LON] = lon
            it[Keys.TIMEZONE] = timezone
            it[Keys.USING_DEVICE_LOCATION] = usingDeviceLocation
        }
    }

    suspend fun setDailyPageGoal(pagesPerDay: Int) {
        context.dataStore.edit { it[Keys.DAILY_PAGE_GOAL] = pagesPerDay.coerceIn(1, 50) }
    }

    suspend fun setKhatamTargetDays(days: Int) {
        val safeDays = days.coerceIn(7, 365)
        val computedGoal = com.example.domain.usecase.KhatamPlanner.pagesPerDayForTarget(safeDays)
        context.dataStore.edit {
            it[Keys.KHATAM_TARGET_DAYS] = safeDays
            it[Keys.DAILY_PAGE_GOAL] = computedGoal
        }
    }

    suspend fun recordDailyPageRead() {
        context.dataStore.edit { prefs ->
            val updated = com.example.domain.usecase.KhatamPlanner.recordPageRead(
                storedPagesToday = prefs[Keys.PAGES_READ_TODAY] ?: 0,
                lastReadDateKey = prefs[Keys.LAST_READ_DATE_KEY] ?: "",
                storedStreak = prefs[Keys.READING_STREAK_DAYS] ?: 0
            )
            prefs[Keys.PAGES_READ_TODAY] = updated.pagesReadToday
            prefs[Keys.LAST_READ_DATE_KEY] = updated.lastReadDateKey
            prefs[Keys.READING_STREAK_DAYS] = updated.readingStreakDays
        }
    }

    suspend fun resetPagesReadToday() {
        context.dataStore.edit { prefs ->
            prefs[Keys.PAGES_READ_TODAY] = 0
        }
    }

    suspend fun setHifzHideText(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HIFZ_HIDE_TEXT] = enabled }
    }

    suspend fun setShowTajweedHints(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_TAJWEED_HINTS] = enabled }
    }

    suspend fun setTasbihCount(count: Int) {
        context.dataStore.edit { it[Keys.TASBIH_COUNT] = count.coerceAtLeast(0) }
    }

    suspend fun setTasbihTarget(target: Int) {
        context.dataStore.edit { it[Keys.TASBIH_TARGET] = target.coerceIn(1, 10000) }
    }

    suspend fun setTasbihPresetIndex(index: Int) {
        context.dataStore.edit { it[Keys.TASBIH_PRESET_INDEX] = index.coerceAtLeast(0) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun adjustQada(prayerKey: String, delta: Int) {
        context.dataStore.edit { prefs ->
            val key = when (prayerKey) {
                "FAJR" -> Keys.QADA_FAJR
                "DHUHR" -> Keys.QADA_DHUHR
                "ASR" -> Keys.QADA_ASR
                "MAGHRIB" -> Keys.QADA_MAGHRIB
                "ISHA" -> Keys.QADA_ISHA
                "WITR" -> Keys.QADA_WITR
                "FASTS" -> Keys.QADA_FASTS
                else -> return@edit
            }
            val next = ((prefs[key] ?: 0) + delta).coerceIn(0, 99999)
            prefs[key] = next
        }
    }

    suspend fun addQadaFullDay() {
        context.dataStore.edit { prefs ->
            prefs[Keys.QADA_FAJR] = ((prefs[Keys.QADA_FAJR] ?: 0) + 1).coerceAtMost(99999)
            prefs[Keys.QADA_DHUHR] = ((prefs[Keys.QADA_DHUHR] ?: 0) + 1).coerceAtMost(99999)
            prefs[Keys.QADA_ASR] = ((prefs[Keys.QADA_ASR] ?: 0) + 1).coerceAtMost(99999)
            prefs[Keys.QADA_MAGHRIB] = ((prefs[Keys.QADA_MAGHRIB] ?: 0) + 1).coerceAtMost(99999)
            prefs[Keys.QADA_ISHA] = ((prefs[Keys.QADA_ISHA] ?: 0) + 1).coerceAtMost(99999)
            prefs[Keys.QADA_WITR] = ((prefs[Keys.QADA_WITR] ?: 0) + 1).coerceAtMost(99999)
        }
    }

    suspend fun resetAllQada() {
        context.dataStore.edit { prefs ->
            prefs[Keys.QADA_FAJR] = 0
            prefs[Keys.QADA_DHUHR] = 0
            prefs[Keys.QADA_ASR] = 0
            prefs[Keys.QADA_MAGHRIB] = 0
            prefs[Keys.QADA_ISHA] = 0
            prefs[Keys.QADA_WITR] = 0
            prefs[Keys.QADA_FASTS] = 0
        }
    }

    suspend fun resetAllHubCounters() {
        context.dataStore.edit { prefs ->
            prefs[Keys.TASBIH_COUNT] = 0
            prefs[Keys.QADA_FAJR] = 0
            prefs[Keys.QADA_DHUHR] = 0
            prefs[Keys.QADA_ASR] = 0
            prefs[Keys.QADA_MAGHRIB] = 0
            prefs[Keys.QADA_ISHA] = 0
            prefs[Keys.QADA_WITR] = 0
            prefs[Keys.QADA_FASTS] = 0
        }
    }

    suspend fun setUseSimpleQuickIcons(simple: Boolean) {
        context.dataStore.edit { it[Keys.USE_SIMPLE_QUICK_ICONS] = simple }
    }

    suspend fun setDuaShowTransliteration(show: Boolean) {
        context.dataStore.edit { it[Keys.DUA_SHOW_TRANSLIT] = show }
    }

    suspend fun setDuaShowUrdu(show: Boolean) {
        context.dataStore.edit { it[Keys.DUA_SHOW_URDU] = show }
    }

    suspend fun toggleFavoriteWallpaper(wallpaperId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_WALLPAPERS] ?: emptySet()
            prefs[Keys.FAVORITE_WALLPAPERS] = if (wallpaperId in current) {
                current - wallpaperId
            } else {
                current + wallpaperId
            }
        }
    }

    suspend fun setFavoriteWallpaperIds(ids: Set<String>) {
        context.dataStore.edit { it[Keys.FAVORITE_WALLPAPERS] = ids }
    }

    suspend fun setAdhkarItemCount(dateKey: String, duaId: String, count: Int) {
        context.dataStore.edit { prefs ->
            val existingDate = prefs[Keys.ADHKAR_DATE] ?: ""
            val map = if (existingDate == dateKey) {
                parseAdhkarProgress(prefs[Keys.ADHKAR_PROGRESS] ?: "").toMutableMap()
            } else {
                mutableMapOf()
            }
            if (count <= 0) map.remove(duaId) else map[duaId] = count.coerceAtMost(999)
            prefs[Keys.ADHKAR_DATE] = dateKey
            prefs[Keys.ADHKAR_PROGRESS] = encodeAdhkarProgress(map)
        }
    }

    suspend fun resetAdhkarForIds(dateKey: String, ids: Set<String>) {
        context.dataStore.edit { prefs ->
            val existingDate = prefs[Keys.ADHKAR_DATE] ?: ""
            val map = if (existingDate == dateKey) {
                parseAdhkarProgress(prefs[Keys.ADHKAR_PROGRESS] ?: "").toMutableMap()
            } else {
                mutableMapOf()
            }
            ids.forEach { map.remove(it) }
            prefs[Keys.ADHKAR_DATE] = dateKey
            prefs[Keys.ADHKAR_PROGRESS] = encodeAdhkarProgress(map)
        }
    }

    suspend fun setAdhkarReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ADHKAR_REMINDER_ENABLED] = enabled }
    }

    suspend fun restoreFromBackupSettings(restored: UserSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = restored.language
            prefs[Keys.THEME_MODE] = restored.themeMode.name
            prefs[Keys.UI_STYLE] = restored.uiStyle.name
            prefs[Keys.FONT_SIZE] = restored.fontSize.name
            prefs[Keys.READING_MODE] = restored.readingMode.name
            prefs[Keys.ARABIC_SCRIPT] = restored.arabicScript.name
            prefs[Keys.TWO_PAGE_LANDSCAPE] = restored.twoPageLandscape
            prefs[Keys.NIGHT_MODE] = restored.nightMode
            prefs[Keys.KEEP_SCREEN_ON] = restored.keepScreenOn
            prefs[Keys.RECITER_ID] = restored.selectedReciterId
            prefs[Keys.AUTO_PLAY] = restored.autoPlay
            prefs[Keys.PLAYBACK_SPEED] = restored.playbackSpeed
            prefs[Keys.FOLLOW_AUDIO] = restored.followAudioInReader
            prefs[Keys.ALLOW_MOBILE_DATA] = restored.allowMobileDataDownloads
            prefs[Keys.TRANSLATION_ID] = restored.selectedTranslationId
            prefs[Keys.TAFSIR_ID] = restored.selectedTafsirId
            prefs[Keys.SHOW_TRANSLATION] = restored.showTranslationInTextMode
            prefs[Keys.CALC_METHOD] = restored.calculationMethod
            prefs[Keys.ASR_METHOD] = restored.asrMethod
            prefs[Keys.TIME_FORMAT] = restored.timeFormat.name
            prefs[Keys.PRAYER_NOTIFS] = restored.prayerNotificationsEnabled
            prefs[Keys.ENABLED_PRAYERS] = restored.enabledPrayerAlerts
            prefs[Keys.NOTIFICATIONS] = restored.notificationsEnabled
            prefs[Keys.CITY_ID] = restored.selectedCityId
            prefs[Keys.CITY_NAME] = restored.selectedCityName
            prefs[Keys.LAT] = restored.selectedLat
            prefs[Keys.LON] = restored.selectedLon
            prefs[Keys.TIMEZONE] = restored.selectedTimezone
            prefs[Keys.USING_DEVICE_LOCATION] = restored.usingDeviceLocation
            prefs[Keys.DAILY_PAGE_GOAL] = restored.dailyPageGoal.coerceIn(1, 50)
            prefs[Keys.KHATAM_TARGET_DAYS] = restored.khatamTargetDays.coerceIn(7, 365)
            prefs[Keys.PAGES_READ_TODAY] = restored.pagesReadToday.coerceAtLeast(0)
            prefs[Keys.LAST_READ_DATE_KEY] = restored.lastReadDateKey
            prefs[Keys.READING_STREAK_DAYS] = restored.readingStreakDays.coerceAtLeast(0)
            prefs[Keys.HIFZ_HIDE_TEXT] = restored.hifzHideText
            prefs[Keys.SHOW_TAJWEED_HINTS] = restored.showTajweedHints
            prefs[Keys.TASBIH_COUNT] = restored.tasbihCount.coerceAtLeast(0)
            prefs[Keys.TASBIH_TARGET] = restored.tasbihTarget.coerceIn(1, 10000)
            prefs[Keys.TASBIH_PRESET_INDEX] = restored.tasbihPresetIndex.coerceAtLeast(0)
            prefs[Keys.HAPTICS_ENABLED] = restored.hapticsEnabled
            prefs[Keys.QADA_FAJR] = restored.qadaFajr.coerceAtLeast(0)
            prefs[Keys.QADA_DHUHR] = restored.qadaDhuhr.coerceAtLeast(0)
            prefs[Keys.QADA_ASR] = restored.qadaAsr.coerceAtLeast(0)
            prefs[Keys.QADA_MAGHRIB] = restored.qadaMaghrib.coerceAtLeast(0)
            prefs[Keys.QADA_ISHA] = restored.qadaIsha.coerceAtLeast(0)
            prefs[Keys.QADA_WITR] = restored.qadaWitr.coerceAtLeast(0)
            prefs[Keys.QADA_FASTS] = restored.qadaFasts.coerceAtLeast(0)
            prefs[Keys.USE_SIMPLE_QUICK_ICONS] = restored.useSimpleQuickIcons
            prefs[Keys.DUA_SHOW_TRANSLIT] = restored.duaShowTransliteration
            prefs[Keys.DUA_SHOW_URDU] = restored.duaShowUrdu
            prefs[Keys.FAVORITE_WALLPAPERS] = restored.favoriteWallpaperIds
            prefs[Keys.ADHKAR_REMINDER_ENABLED] = restored.adhkarReminderEnabled
        }
    }

    companion object {
        fun parseAdhkarProgress(raw: String): Map<String, Int> {
            if (raw.isBlank()) return emptyMap()
            return buildMap {
                raw.split(",").forEach { entry ->
                    val parts = entry.split(":", limit = 2)
                    if (parts.size == 2) {
                        val key = parts[0].trim()
                        val value = parts[1].trim().toIntOrNull()
                        if (key.isNotEmpty() && value != null && value > 0) {
                            put(key, value)
                        }
                    }
                }
            }
        }

        fun encodeAdhkarProgress(map: Map<String, Int>): String {
            return map.entries
                .filter { it.key.isNotBlank() && it.value > 0 }
                .joinToString(",") { "${it.key}:${it.value}" }
        }
    }
}
