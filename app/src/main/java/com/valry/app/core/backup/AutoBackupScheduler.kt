package com.valry.app.core.backup

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.valry.app.data.local.AutoBackupPreferences
import com.valry.app.domain.backup.AutoBackupFrequency
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AutoBackupEntryPoint {
    fun autoBackupRunner(): AutoBackupRunner
    fun autoBackupPreferences(): AutoBackupPreferences
}

object AutoBackupScheduler {
    const val ACTION_AUTO_BACKUP = "com.valry.app.ACTION_AUTO_BACKUP"
    private const val REQUEST_CODE = 6042

    fun scheduleOrCancel(
        context: Context,
        enabled: Boolean,
        frequency: AutoBackupFrequency,
        hasFolder: Boolean,
    ) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildAlarmPendingIntent(appContext)
        alarmManager.cancel(pendingIntent)

        if (enabled && hasFolder) {
            val interval = frequency.intervalMillis
            val firstTriggerAt = System.currentTimeMillis() + interval
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                firstTriggerAt,
                interval,
                pendingIntent,
            )
        }
    }

    fun rescheduleIfEnabledOnBoot(context: Context) {
        val appContext = context.applicationContext
        val entryPoint = EntryPointAccessors.fromApplication(appContext, AutoBackupEntryPoint::class.java)
        val settings = entryPoint.autoBackupPreferences().read()
        scheduleOrCancel(
            context = appContext,
            enabled = settings.enabled,
            frequency = settings.frequency,
            hasFolder = settings.hasFolder,
        )
    }

    private fun buildAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, AutoBackupReceiver::class.java).apply {
            action = ACTION_AUTO_BACKUP
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

class AutoBackupReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        when (intent?.action) {
            AutoBackupScheduler.ACTION_AUTO_BACKUP -> {
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        val entryPoint = EntryPointAccessors.fromApplication(
                            appContext,
                            AutoBackupEntryPoint::class.java,
                        )
                        entryPoint.autoBackupRunner().runIfDue()
                    } catch (_: Throwable) {
                        // Failures are recorded inside AutoBackupRunner and shown inside JsonBackupSheet.
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
            Intent.ACTION_BOOT_COMPLETED -> {
                runCatching { AutoBackupScheduler.rescheduleIfEnabledOnBoot(appContext) }
            }
        }
    }
}
