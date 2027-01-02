package com.example.common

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
import android.text.format.DateFormat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import java.util.Calendar
import java.util.Locale

data class StreakReminderPrefs(
    val enabled: Boolean = false,
    val hourOfDay: Int = StreakReminderManager.DEFAULT_HOUR
)

object StreakReminderManager {
    private const val PREFS_NAME = "minesweeper_settings_prefs"
    private const val KEY_ENABLED = "streak_reminder_enabled"
    private const val KEY_HOUR = "streak_reminder_hour"
    private const val REQUEST_CODE = 4201
    private const val NOTIFICATION_ID = 4202
    const val CHANNEL_ID = "daily_sweep_reminder"
    const val ACTION_FIRE_REMINDER = "com.example.action.FIRE_STREAK_REMINDER"
    const val DEFAULT_HOUR = 20

    val AVAILABLE_HOURS = listOf(18, 19, 20, 21)

    fun readPrefs(context: Context): StreakReminderPrefs {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hour = prefs.getInt(KEY_HOUR, DEFAULT_HOUR).takeIf { it in 0..23 } ?: DEFAULT_HOUR
        return StreakReminderPrefs(
            enabled = prefs.getBoolean(KEY_ENABLED, false),
            hourOfDay = hour
        )
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hour = prefs.getInt(KEY_HOUR, DEFAULT_HOUR).takeIf { it in 0..23 } ?: DEFAULT_HOUR
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
        if (enabled) {
            schedule(appContext, hour)
        } else {
            cancel(appContext)
        }
    }

    fun setHour(context: Context, hourOfDay: Int) {
        val appContext = context.applicationContext
        val safeHour = hourOfDay.coerceIn(0, 23)
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean(KEY_ENABLED, false)
        prefs.edit().putInt(KEY_HOUR, safeHour).apply()
        if (enabled) {
            schedule(appContext, safeHour)
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.reminder_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.reminder_channel_desc)
        }
        manager.createNotificationChannel(channel)
    }

    fun schedule(context: Context, hourOfDay: Int = readPrefs(context).hourOfDay) {
        val appContext = context.applicationContext
        ensureChannel(appContext)
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val now = System.currentTimeMillis()
        val triggerAt = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hourOfDay.coerceIn(0, 23))
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now + 5 * 60_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }.timeInMillis
        val pendingIntent = reminderPendingIntent(appContext)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } else {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    fun syncSchedule(context: Context) {
        val prefs = readPrefs(context)
        if (prefs.enabled) {
            schedule(context, prefs.hourOfDay)
        } else {
            cancel(context)
        }
    }

    fun cancel(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(reminderPendingIntent(appContext))
    }

    private fun reminderPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, StreakReminderReceiver::class.java).apply {
            action = ACTION_FIRE_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
    }

    fun formatHourLabel(context: Context, hourOfDay: Int): String =
        formatHourLabel(hourOfDay, is24Hour = DateFormat.is24HourFormat(context))

    fun formatHourLabel(hourOfDay: Int, is24Hour: Boolean = false): String {
        val normalizedHour = hourOfDay.coerceIn(0, 23)
        if (is24Hour) {
            return String.format(Locale.US, "%02d:00", normalizedHour)
        }
        val h12 = when {
            normalizedHour == 0 -> 12
            normalizedHour > 12 -> normalizedHour - 12
            else -> normalizedHour
        }
        val suffix = if (normalizedHour >= 12) "PM" else "AM"
        return "$h12 $suffix"
    }

    internal fun isWithinReminderWindow(currentHourOfDay: Int, targetHourOfDay: Int): Boolean {
        val current = currentHourOfDay.coerceIn(0, 23)
        val target = targetHourOfDay.coerceIn(0, 23)
        // Allow up to 1 hour early for AlarmManager.setInexactRepeating batching, while
        // still rejecting post-midnight Doze wake-ups (0..target-2).
        val earliestAllowed = (target - 1).coerceAtLeast(0)
        return current >= earliestAllowed
    }

    internal fun maybePostNotification(
        context: Context,
        currentHourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    ) {
        val prefs = readPrefs(context)
        if (!prefs.enabled) return
        if (!isWithinReminderWindow(currentHourOfDay, prefs.hourOfDay)) return
        if (!hasNotificationPermission(context)) return

        val snapshot = DailySweepSnapshotReader.read(context)
        if (snapshot.allCompleted || snapshot.totalCount == 0) return

        ensureChannel(context)
        val remaining = (snapshot.totalCount - snapshot.completedCount).coerceAtLeast(1)
        val nextTitle = snapshot.nextUnfinishedGame?.let { gameTitleFor(context, it) }
        val body = if (nextTitle != null) {
            context.getString(R.string.reminder_notif_body_with_next, remaining, nextTitle)
        } else {
            context.getString(R.string.reminder_notif_body_generic, remaining)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.reminder_notif_title))
            .setContentText(body)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(
                DailySweepDeepLinks.buildLaunchPendingIntent(
                    context = context,
                    requestCode = REQUEST_CODE + 10,
                    destination = snapshot.nextUnfinishedGame
                )
            )
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }
}

class StreakReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED -> {
                StreakReminderManager.syncSchedule(context)
            }
            StreakReminderManager.ACTION_FIRE_REMINDER -> {
                StreakReminderManager.maybePostNotification(context)
                StreakReminderManager.syncSchedule(context)
            }
        }
    }
}
