package com.example

import android.app.Application
import android.os.StrictMode
import com.example.audio.AudioController
import com.example.data.download.DownloadRepository
import com.example.data.prefs.AppPreferences
import com.example.data.quran.CatalogRepository
import com.example.data.quran.QuranDatabase
import com.example.data.quran.QuranRepository
import com.example.data.user.UserDatabase
import com.example.data.user.UserRepository
import com.example.feature.qibla.PrayerScheduler
import com.example.sensors.CompassSensor
import com.example.sensors.LocationSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val preferences = AppPreferences(application)
    val quranDatabase: QuranDatabase by lazy { QuranDatabase.create(application) }
    val userDatabase: UserDatabase by lazy { UserDatabase.create(application) }
    val catalogRepository: CatalogRepository by lazy { CatalogRepository(application) }
    val quranRepository: QuranRepository by lazy {
        QuranRepository(application, quranDatabase, userDatabase)
    }
    val userRepository: UserRepository by lazy { UserRepository(userDatabase) }
    val hdPageManager: com.example.data.quran.HdPageManager by lazy {
        com.example.data.quran.HdPageManager(application)
    }
    val hadithRepository: com.example.data.hadith.HadithRepository by lazy {
        com.example.data.hadith.HadithRepository(application)
    }
    val downloadRepository: DownloadRepository by lazy {
        DownloadRepository(application, userDatabase.downloadDao(), quranRepository, catalogRepository, preferences, hdPageManager)
    }
    val compassSensor: CompassSensor by lazy { CompassSensor(application) }
    val locationSource: LocationSource by lazy { LocationSource(application) }
    val audioController: AudioController by lazy {
        AudioController(application, quranRepository, userRepository, downloadRepository, catalogRepository, preferences)
    }
}

class QuranApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectNetwork()
                    .penaltyLog()
                    .build()
            )
        }
        container = AppContainer(this)

        appScope.launch {
            runCatching { container.downloadRepository.reconcileStaleDownloads() }
        }

        appScope.launch {
            container.preferences.settings
                .distinctUntilChangedBy { s ->
                    listOf(
                        s.notificationsEnabled,
                        s.prayerNotificationsEnabled,
                        s.enabledPrayerAlerts,
                        s.selectedLat,
                        s.selectedLon,
                        s.selectedTimezone,
                        s.selectedCityName,
                        s.calculationMethod,
                        s.asrMethod
                    )
                }
                .collectLatest { settings ->
                    PrayerScheduler.syncFromSettings(this@QuranApp, settings)
                }
        }
    }
}
