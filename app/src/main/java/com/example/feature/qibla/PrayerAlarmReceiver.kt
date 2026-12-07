package com.example.feature.qibla

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.UserSettings
import com.example.domain.usecase.AsrMethod
import com.example.domain.usecase.CalculationMethod
import com.example.domain.usecase.DailyPrayerTimes
import com.example.domain.usecase.PrayerTimesCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val prefs = AppPreferences(appContext)
                val settings = prefs.settings.first()

                val isSystemRefresh = action == Intent.ACTION_BOOT_COMPLETED ||
                    action == Intent.ACTION_MY_PACKAGE_REPLACED ||
                    action == Intent.ACTION_TIME_CHANGED ||
                    action == Intent.ACTION_TIMEZONE_CHANGED

                if (!isSystemRefresh && settings.notificationsEnabled && settings.prayerNotificationsEnabled) {
                    val hasPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                        ContextCompat.checkSelfPermission(
                            appContext,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED

                    if (hasPermission) {
                        val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "Prayer"
                        val cityName = intent.getStringExtra(EXTRA_CITY_NAME) ?: settings.selectedCityName
                        showPrayerNotification(appContext, prayerName, cityName)
                    }
                }

                // Always reschedule the next occurrence after firing or on system boot/time change
                PrayerScheduler.syncFromSettings(appContext, settings)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showPrayerNotification(context: Context, prayerName: String, cityName: String) {
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channelId = "prayer_times_channel"
            val channel = NotificationChannel(
                channelId,
                context.getString(R.string.notification_prayer_channel),
                NotificationManager.IMPORTANCE_DEFAULT
            )
            nm.createNotificationChannel(channel)

            val localizedPrayer = when (prayerName.uppercase()) {
                "FAJR" -> context.getString(R.string.prayer_fajr)
                "DHUHR" -> context.getString(R.string.prayer_dhuhr)
                "ASR" -> context.getString(R.string.prayer_asr)
                "MAGHRIB" -> context.getString(R.string.prayer_maghrib)
                "ISHA" -> context.getString(R.string.prayer_isha)
                else -> prayerName
            }

            val activityIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openIntent = PendingIntent.getActivity(
                context,
                0,
                activityIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(context.getString(R.string.notification_prayer_title, localizedPrayer))
                .setContentText(
                    if (cityName.isNotBlank()) {
                        context.getString(R.string.notification_prayer_body_city, localizedPrayer, cityName)
                    } else {
                        context.getString(R.string.notification_prayer_body, localizedPrayer)
                    }
                )
                .setContentIntent(openIntent)
                .setAutoCancel(true)
                .build()

            nm.notify(prayerName.hashCode(), notification)
        }
    }

    companion object {
        const val ACTION_PRAYER_ALARM = "com.example.action.PRAYER_ALARM"
        const val EXTRA_PRAYER_NAME = "prayer_name"
        const val EXTRA_CITY_NAME = "city_name"
    }
}

class PrayerRescheduleWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        PrayerScheduler.syncFromPreferences(applicationContext)
        return Result.success()
    }
}

object PrayerScheduler {
    private const val PERIODIC_WORK_NAME = "daily_prayer_reschedule_work"

    suspend fun syncFromPreferences(context: Context) {
        val settings = AppPreferences(context.applicationContext).settings.first()
        syncFromSettings(context.applicationContext, settings)
    }

    fun syncFromSettings(context: Context, settings: UserSettings) {
        val appContext = context.applicationContext
        if (settings.notificationsEnabled && settings.prayerNotificationsEnabled) {
            val zone = runCatching { ZoneId.of(settings.selectedTimezone) }.getOrElse { ZoneId.systemDefault() }
            val today = LocalDate.now(zone)
            val times = PrayerTimesCalculator.calculate(
                date = today,
                latitude = settings.selectedLat,
                longitude = settings.selectedLon,
                timezoneId = settings.selectedTimezone,
                method = CalculationMethod.fromId(settings.calculationMethod),
                asrMethod = AsrMethod.fromId(settings.asrMethod)
            )
            scheduleDailyAlarms(
                context = appContext,
                times = times,
                cityName = settings.selectedCityName,
                timezoneId = settings.selectedTimezone,
                enabledPrayers = settings.enabledPrayerAlerts,
                calculationMethod = settings.calculationMethod,
                asrMethod = settings.asrMethod,
                latitude = settings.selectedLat,
                longitude = settings.selectedLon
            )
            enqueuePeriodicWorker(appContext)
        } else {
            cancelAll(appContext)
        }
    }

    fun scheduleDailyAlarms(
        context: Context,
        times: DailyPrayerTimes,
        cityName: String,
        timezoneId: String,
        enabledPrayers: Set<String>,
        calculationMethod: String = "KARACHI",
        asrMethod: String = "STANDARD",
        latitude: Double = 34.0837,
        longitude: Double = 74.7973
    ) {
        runCatching {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val zone = runCatching { ZoneId.of(timezoneId) }.getOrElse { ZoneId.systemDefault() }
            val today = LocalDate.now(zone)
            val tomorrow = today.plusDays(1)
            val tomorrowTimes = PrayerTimesCalculator.calculate(
                date = tomorrow,
                latitude = latitude,
                longitude = longitude,
                timezoneId = timezoneId,
                method = CalculationMethod.fromId(calculationMethod),
                asrMethod = AsrMethod.fromId(asrMethod)
            )

            val entries = listOf(
                Triple("FAJR", "Fajr", times.fajr to tomorrowTimes.fajr),
                Triple("DHUHR", "Dhuhr", times.dhuhr to tomorrowTimes.dhuhr),
                Triple("ASR", "Asr", times.asr to tomorrowTimes.asr),
                Triple("MAGHRIB", "Maghrib", times.maghrib to tomorrowTimes.maghrib),
                Triple("ISHA", "Isha", times.isha to tomorrowTimes.isha)
            )
            val nowMillis = System.currentTimeMillis()
            entries.forEachIndexed { idx, (key, label, pairTimes) ->
                val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                    action = PrayerAlarmReceiver.ACTION_PRAYER_ALARM
                    putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_NAME, label)
                    putExtra(PrayerAlarmReceiver.EXTRA_CITY_NAME, cityName)
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    100 + idx,
                    intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                if (key in enabledPrayers) {
                    var triggerMillis = today.atTime(pairTimes.first).atZone(zone).toInstant().toEpochMilli()
                    if (triggerMillis <= nowMillis + 15_000L) {
                        triggerMillis = tomorrow.atTime(pairTimes.second).atZone(zone).toInstant().toEpochMilli()
                    }
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
                } else {
                    alarmManager.cancel(pi)
                }
            }
        }
    }

    private fun enqueuePeriodicWorker(context: Context) {
        runCatching {
            val req = PeriodicWorkRequestBuilder<PrayerRescheduleWorker>(12, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req
            )
        }
    }

    fun cancelAll(context: Context) {
        runCatching {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            for (idx in 0..4) {
                val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                    action = PrayerAlarmReceiver.ACTION_PRAYER_ALARM
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    100 + idx,
                    intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE
                )
                if (pi != null) alarmManager.cancel(pi)
            }
            WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_WORK_NAME)
        }
    }
}
