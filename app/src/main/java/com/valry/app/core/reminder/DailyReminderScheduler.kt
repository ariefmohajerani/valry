package com.valry.app.core.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.valry.app.MainActivity
import com.valry.app.R
import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.i18n.pick
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs

object DailyReminderScheduler {
    const val ACTION_DAILY_REMINDER = "com.valry.app.ACTION_DAILY_REMINDER"
    const val CHANNEL_ID = "valry_daily_reminder"
    private const val NOTIFICATION_ID = 6012
    private const val REQUEST_CODE = 6012
    private const val PREFS_REMINDER = "valry_reminder_prefs"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_HOUR = "hour"
    private const val KEY_MINUTE = "minute"

    fun computeNextReminderTriggerMillis(
        hour: Int,
        minute: Int,
        now: ZonedDateTime = ZonedDateTime.now(ZoneId.systemDefault()),
    ): Long {
        val clampedHour = hour.coerceIn(0, 23)
        val clampedMinute = minute.coerceIn(0, 59)
        var target = now
            .withHour(clampedHour)
            .withMinute(clampedMinute)
            .withSecond(0)
            .withNano(0)
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        return target.toInstant().toEpochMilli()
    }

    fun formatDeviceTimeZoneLabel(
        zoneId: ZoneId = ZoneId.systemDefault(),
        now: ZonedDateTime = ZonedDateTime.now(zoneId),
    ): String {
        val totalSeconds = now.offset.totalSeconds
        val offsetLabel = if (totalSeconds == 0) {
            "UTC"
        } else {
            val sign = if (totalSeconds > 0) "+" else "-"
            val absSeconds = abs(totalSeconds)
            val hours = absSeconds / 3600
            val minutes = (absSeconds % 3600) / 60
            if (minutes == 0) {
                "UTC$sign$hours"
            } else {
                "UTC$sign$hours:%02d".format(minutes)
            }
        }
        val name = when (zoneId.id) {
            "Asia/Jakarta", "Asia/Pontianak" -> "WIB"
            "Asia/Makassar" -> "WITA"
            "Asia/Jayapura" -> "WIT"
            else -> zoneId.id
        }
        return "$name ($offsetLabel)"
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.applicationContext
            .getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    fun openExactAlarmSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return runCatching {
            val intent = Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:${context.packageName}"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess
    }

    fun scheduleOrCancel(
        context: Context,
        enabled: Boolean,
        hour: Int,
        minute: Int = 0,
    ) {
        val appContext = context.applicationContext
        val clampedHour = hour.coerceIn(0, 23)
        val clampedMinute = minute.coerceIn(0, 59)
        appContext.getSharedPreferences(PREFS_REMINDER, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_ENABLED, enabled)
            putInt(KEY_HOUR, clampedHour)
            putInt(KEY_MINUTE, clampedMinute)
        }

        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildAlarmPendingIntent(appContext)
        alarmManager.cancel(pendingIntent)

        if (!enabled) return

        val triggerAtMillis = computeNextReminderTriggerMillis(
            hour = clampedHour,
            minute = clampedMinute,
            now = ZonedDateTime.now(ZoneId.systemDefault()),
        )

        if (canScheduleExactAlarms(appContext)) {
            val scheduledExact = runCatching {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
            }.isSuccess
            if (scheduledExact) return
        }

        runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent,
            )
        }
    }

    fun rescheduleIfEnabled(context: Context) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_REMINDER, Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean(KEY_ENABLED, false)
        val hour = prefs.getInt(KEY_HOUR, 20)
        val minute = prefs.getInt(KEY_MINUTE, 0)
        if (enabled) {
            scheduleOrCancel(appContext, enabled = true, hour = hour, minute = minute)
        }
    }

    fun rescheduleIfEnabledOnBoot(context: Context) {
        rescheduleIfEnabled(context)
    }

    fun showReminderNotification(context: Context): Boolean {
        val appContext = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }

        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        val uiPrefs = appContext.getSharedPreferences("valry_ui_prefs", Context.MODE_PRIVATE)
        val lang = ValryLanguage.fromCode(uiPrefs.getString("app_language", null))

        val channel = NotificationChannel(
            CHANNEL_ID,
            lang.pick("Pengingat Catatan Harian", "Daily Ledger Reminder"),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = lang.pick(
                "Pengingat harian untuk mencatat transaksi di Valry",
                "Daily reminder to log your expenses and income in Valry",
            )
        }
        manager.createNotificationChannel(channel)

        val openAppIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            appContext,
            REQUEST_CODE + 1,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(lang.pick("Sudah catat pengeluaran hari ini?", "Logged today's expenses yet?"))
            .setContentText(
                lang.pick(
                    "Buka Valry dan catat transaksi harianmu hanya dalam beberapa detik.",
                    "Open Valry and log your daily transactions in seconds.",
                ),
            )
            .setColor(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    ContextCompat.getColor(appContext, android.R.color.system_accent1_500)
                } else {
                    0xFF44538F.toInt()
                },
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        return runCatching { manager.notify(NOTIFICATION_ID, notification) }.isSuccess
    }

    private fun buildAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = ACTION_DAILY_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            DailyReminderScheduler.ACTION_DAILY_REMINDER -> {
                DailyReminderScheduler.showReminderNotification(context)
                DailyReminderScheduler.rescheduleIfEnabled(context)
            }
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
            -> {
                DailyReminderScheduler.rescheduleIfEnabled(context)
            }
        }
    }
}
