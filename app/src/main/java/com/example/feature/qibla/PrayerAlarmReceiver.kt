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
import com.example.MainActivity
import com.example.R
import com.example.domain.usecase.DailyPrayerTimes
import java.time.LocalDate
import java.time.ZoneId

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val prayerName = intent.getStringExtra("prayer_name") ?: "Prayer"
        val cityName = intent.getStringExtra("city_name") ?: ""

        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channelId = "prayer_times_channel"
            val channel = NotificationChannel(
                channelId,
                "Prayer Times",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            nm.createNotificationChannel(channel)

            val openIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("$prayerName Time")
                .setContentText(if (cityName.isNotBlank()) "It is time for $prayerName in $cityName." else "It is time for $prayerName.")
                .setContentIntent(openIntent)
                .setAutoCancel(true)
                .build()

            nm.notify(prayerName.hashCode(), notification)
        }
    }
}

object PrayerScheduler {
    fun scheduleDailyAlarms(
        context: Context,
        times: DailyPrayerTimes,
        cityName: String,
        timezoneId: String,
        enabledPrayers: Set<String>
    ) {
        runCatching {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val zone = runCatching { ZoneId.of(timezoneId) }.getOrElse { ZoneId.systemDefault() }
            val entries = listOf(
                "FAJR" to ("Fajr" to times.fajr),
                "DHUHR" to ("Dhuhr" to times.dhuhr),
                "ASR" to ("Asr" to times.asr),
                "MAGHRIB" to ("Maghrib" to times.maghrib),
                "ISHA" to ("Isha" to times.isha)
            )
            val nowMillis = System.currentTimeMillis()
            entries.forEachIndexed { idx, (key, pair) ->
                val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                    putExtra("prayer_name", pair.first)
                    putExtra("city_name", cityName)
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    100 + idx,
                    intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                if (key in enabledPrayers) {
                    var triggerMillis = LocalDate.now().atTime(pair.second).atZone(zone).toInstant().toEpochMilli()
                    if (triggerMillis <= nowMillis) {
                        triggerMillis = LocalDate.now().plusDays(1).atTime(pair.second).atZone(zone).toInstant().toEpochMilli()
                    }
                    alarmManager.set(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
                } else {
                    alarmManager.cancel(pi)
                }
            }
        }
    }

    fun cancelAll(context: Context) {
        runCatching {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            for (idx in 0..4) {
                val pi = PendingIntent.getBroadcast(
                    context,
                    100 + idx,
                    Intent(context, PrayerAlarmReceiver::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE
                )
                if (pi != null) alarmManager.cancel(pi)
            }
        }
    }
}
