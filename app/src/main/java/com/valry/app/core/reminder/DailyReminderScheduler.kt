package com.valry.app.core.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.valry.app.MainActivity
import com.valry.app.R
import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.i18n.pick
import java.util.Calendar

object DailyReminderScheduler {
    const val ACTION_DAILY_REMINDER = "com.valry.app.ACTION_DAILY_REMINDER"
    const val CHANNEL_ID = "valry_daily_reminder"
    private const val NOTIFICATION_ID = 6012
    private const val REQUEST_CODE = 6012
    private const val PREFS_REMINDER = "valry_reminder_prefs"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_HOUR = "hour"
    private const val KEY_MINUTE = "minute"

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

        if (enabled) {
            val now = Calendar.getInstance()
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, clampedHour)
                set(Calendar.MINUTE, clampedMinute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (!after(now)) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                target.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pendingIntent,
            )
        }
    }

    fun rescheduleIfEnabledOnBoot(context: Context) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_REMINDER, Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean(KEY_ENABLED, false)
        val hour = prefs.getInt(KEY_HOUR, 20)
        val minute = prefs.getInt(KEY_MINUTE, 0)
        if (enabled) {
            scheduleOrCancel(appContext, enabled = true, hour = hour, minute = minute)
        }
    }

    fun showReminderNotification(context: Context) {
        val appContext = context.applicationContext
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val uiPrefs = appContext.getSharedPreferences("valry_ui_prefs", Context.MODE_PRIVATE)
        val lang = ValryLanguage.fromCode(uiPrefs.getString("app_language", null))

        val channel = NotificationChannel(
            CHANNEL_ID,
            lang.pick("Pengingat Catatan Harian", "Daily Ledger Reminder"),
            NotificationManager.IMPORTANCE_DEFAULT,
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
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    ContextCompat.getColor(appContext, android.R.color.system_accent1_500)
                } else {
                    0xFF44538F.toInt()
                },
            )
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        runCatching { manager.notify(NOTIFICATION_ID, notification) }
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
            }
            Intent.ACTION_BOOT_COMPLETED -> {
                DailyReminderScheduler.rescheduleIfEnabledOnBoot(context)
            }
        }
    }
}
