package com.example.feature.hub

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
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
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/**
 * Optional, user-controlled daily reminder for Morning & Evening Adhkar.
 * Strictly OFF by default — scheduled via WorkManager only when the user enables it.
 */
class AdhkarReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val prefs = AppPreferences(applicationContext)
        val settings = prefs.settings.first()
        if (!settings.notificationsEnabled || !settings.adhkarReminderEnabled) {
            return Result.success()
        }
        val hasPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        if (!hasPerm) return Result.success()

        val isMorning = LocalTime.now().hour < 15
        val title = if (isMorning) "Morning Adhkar Reminder" else "Evening Adhkar Reminder"
        val body = if (isMorning) {
            "Take a quiet moment for your Morning Adhkar checklist."
        } else {
            "Take a quiet moment for your Evening Adhkar checklist."
        }
        showNotification(applicationContext, title, body, if (isMorning) 4101 else 4102)
        return Result.success()
    }

    private fun showNotification(context: Context, title: String, body: String, notifId: Int) {
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channelId = "adhkar_reminder_channel"
            nm.createNotificationChannel(
                NotificationChannel(
                    channelId,
                    "Adhkar Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pi = PendingIntent.getActivity(
                context,
                notifId,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            nm.notify(notifId, notification)
        }
    }
}

object AdhkarReminderScheduler {
    private const val MORNING_WORK = "daily_adhkar_morning_reminder"
    private const val EVENING_WORK = "daily_adhkar_evening_reminder"

    fun sync(context: Context, enabled: Boolean) {
        val wm = runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull() ?: return
        if (!enabled) {
            wm.cancelUniqueWork(MORNING_WORK)
            wm.cancelUniqueWork(EVENING_WORK)
            return
        }
        val morningDelayMin = minutesUntil(7, 30)
        val eveningDelayMin = minutesUntil(18, 0)

        val morningReq = PeriodicWorkRequestBuilder<AdhkarReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(morningDelayMin, TimeUnit.MINUTES)
            .build()
        val eveningReq = PeriodicWorkRequestBuilder<AdhkarReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(eveningDelayMin, TimeUnit.MINUTES)
            .build()

        wm.enqueueUniquePeriodicWork(MORNING_WORK, ExistingPeriodicWorkPolicy.UPDATE, morningReq)
        wm.enqueueUniquePeriodicWork(EVENING_WORK, ExistingPeriodicWorkPolicy.UPDATE, eveningReq)
    }

    private fun minutesUntil(hour: Int, minute: Int): Long {
        val now = ZonedDateTime.now()
        var target = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
        if (!target.isAfter(now)) target = target.plusDays(1)
        return Duration.between(now, target).toMinutes().coerceAtLeast(1L)
    }
}
