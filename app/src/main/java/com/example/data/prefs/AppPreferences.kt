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

enum class ThemeMode { LIGHT, DARK, RAIN_GLASS, DAY_NIGHT, SYSTEM }
enum class UiStyle { CLASSIC, SOFT_NEUMORPHIC }
enum class UnifiedTheme(val id: String) {
    OFF_WHITE("off_white"),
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
    val allowMobileDataDownloads: Boolean = false,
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
    val usingDeviceLocation: Boolean = false
) {
    fun resolveUnifiedTheme(isSystemDark: Boolean = false): UnifiedTheme = when (themeMode) {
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
            allowMobileDataDownloads = prefs[Keys.ALLOW_MOBILE_DATA] ?: false,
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
            usingDeviceLocation = prefs[Keys.USING_DEVICE_LOCATION] ?: false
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
}
