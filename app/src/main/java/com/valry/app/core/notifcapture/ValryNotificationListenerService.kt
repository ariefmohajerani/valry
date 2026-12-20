package com.valry.app.core.notifcapture

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.valry.app.data.local.NotificationCapturePreferences
import com.valry.app.data.repository.IngestResult
import com.valry.app.data.repository.NotificationDraftRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

@EntryPoint
@InstallIn(SingletonComponent::class)
interface NotificationCaptureEntryPoint {
    fun notificationCapturePreferences(): NotificationCapturePreferences
    fun notificationDraftRepository(): NotificationDraftRepository
}

class ValryNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return
        if (sbn.isOngoing) return

        val notification = sbn.notification ?: return
        val flags = notification.flags
        if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        if ((flags and Notification.FLAG_ONGOING_EVENT) != 0) return

        val appContext = applicationContext
        val entryPoint = runCatching {
            EntryPointAccessors.fromApplication(appContext, NotificationCaptureEntryPoint::class.java)
        }.getOrNull() ?: return

        // Fast-path privacy gate: discard any non-whitelisted app before reading extras.
        entryPoint.notificationCapturePreferences().read().resolveMonitoredPackage(pkg) ?: return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val body = bigText.ifBlank {
            extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        }
        if (title.isBlank() && body.isBlank()) return

        val postedAtMillis = if (sbn.postTime > 0L) sbn.postTime else System.currentTimeMillis()
        serviceScope.launch {
            runCatching {
                when (
                    val result = entryPoint.notificationDraftRepository().ingestNotification(
                        packageName = pkg,
                        title = title,
                        text = body,
                        postedAtMillis = postedAtMillis,
                        isSimulation = false,
                    )
                ) {
                    is IngestResult.QueuedDraft -> {
                        DraftNotificationNotifier.showDetectedDraftNotification(
                            context = appContext,
                            draft = result.draft,
                            transferPair = result.transferPair,
                        )
                    }
                    is IngestResult.AutoSaved -> {
                        DraftNotificationNotifier.showAutoSavedNotification(
                            context = appContext,
                            draft = result.draft,
                        )
                    }
                    is IngestResult.AutoSaveFallbackToDraft -> {
                        DraftNotificationNotifier.showInsufficientBalanceNotification(
                            context = appContext,
                            draft = result.draft,
                            check = result.check,
                        )
                    }
                    IngestResult.Ignored,
                    IngestResult.Duplicate,
                    -> Unit
                }
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
