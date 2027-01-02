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
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.valry.app.MainActivity
import com.valry.app.R
import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.i18n.pick
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.data.local.dao.PlanningDao
import com.valry.app.data.local.entity.PlannedBillEntity
import com.valry.app.domain.planning.BillRecurrenceCalculator
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

@EntryPoint
@InstallIn(SingletonComponent::class)
interface BillReminderEntryPoint {
    fun planningDao(): PlanningDao
}

object BillReminderScheduler {
    const val ACTION_BILL_REMINDER = "com.valry.app.ACTION_BILL_REMINDER"
    const val CHANNEL_ID = "valry_bill_due_reminder"
    private const val NOTIFICATION_ID = 6024
    private const val REQUEST_CODE = 6024

    fun syncScheduleAsync(context: Context) {
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            syncScheduleBlocking(appContext)
        }
    }

    internal suspend fun syncScheduleBlocking(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildAlarmPendingIntent(appContext)
        alarmManager.cancel(pendingIntent)

        val bills = runCatching {
            val entryPoint = EntryPointAccessors.fromApplication(
                appContext,
                BillReminderEntryPoint::class.java,
            )
            entryPoint.planningDao().getAllBillsSnapshot()
        }.getOrElse { return }

        val nextBatch = BillRecurrenceCalculator.selectNextBillReminder(bills) ?: return
        if (DailyReminderScheduler.canScheduleExactAlarms(appContext)) {
            val scheduledExact = runCatching {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    nextBatch.triggerAtMillis,
                    pendingIntent,
                )
            }.isSuccess
            if (scheduledExact) return
        }

        runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                nextBatch.triggerAtMillis,
                pendingIntent,
            )
        }
    }

    fun showDueBillsNotification(
        context: Context,
        dueBills: List<PlannedBillEntity>,
        todayEpochDay: Long = LocalDate.now().toEpochDay(),
    ): Boolean {
        if (dueBills.isEmpty()) return false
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
            lang.pick("Pengingat Jatuh Tempo Tagihan", "Bill Due Reminders"),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = lang.pick(
                "Pengingat lokal sebelum tanggal jatuh tempo tagihan di Valry",
                "Local reminders before your planned bill due dates in Valry",
            )
        }
        manager.createNotificationChannel(channel)

        val (title, text) = if (dueBills.size == 1) {
            val bill = dueBills.first()
            val daysLeft = (bill.dueEpochDay - todayEpochDay).coerceAtLeast(0L)
            val dueStatus = when (daysLeft) {
                0L -> lang.pick("jatuh tempo hari ini", "due today")
                1L -> lang.pick("jatuh tempo besok", "due tomorrow")
                else -> lang.pick("jatuh tempo $daysLeft hari lagi", "due in $daysLeft days")
            }
            val amountStr = CurrencyFormatter.formatRupiah(bill.amount)
            lang.pick("Tagihan: ${bill.title}", "Bill Due: ${bill.title}") to
                "$amountStr ($dueStatus)"
        } else {
            val total = dueBills.sumOf { it.amount }
            val totalStr = CurrencyFormatter.formatRupiah(total)
            lang.pick(
                "${dueBills.size} tagihan segera jatuh tempo",
                "${dueBills.size} bills due soon",
            ) to lang.pick(
                "Total $totalStr. Buka Tab Perencanaan untuk melihat detail.",
                "Total $totalStr. Open Planning tab to review.",
            )
        }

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
            .setContentTitle(title)
            .setContentText(text)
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
        val intent = Intent(context, BillReminderReceiver::class.java).apply {
            action = ACTION_BILL_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

class BillReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val appContext = context.applicationContext
        when (action) {
            BillReminderScheduler.ACTION_BILL_REMINDER -> {
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        val entryPoint = EntryPointAccessors.fromApplication(
                            appContext,
                            BillReminderEntryPoint::class.java,
                        )
                        val bills = entryPoint.planningDao().getAllBillsSnapshot()
                        val today = LocalDate.now().toEpochDay()
                        val dueBills = BillRecurrenceCalculator.findBillsDueForReminderToday(bills, today)
                        BillReminderScheduler.showDueBillsNotification(appContext, dueBills, today)
                        BillReminderScheduler.syncScheduleBlocking(appContext)
                    } catch (_: Throwable) {
                        // Keep receiver safe if database is unavailable during cold boot.
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
            -> {
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        BillReminderScheduler.syncScheduleBlocking(appContext)
                    } catch (_: Throwable) {
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}
