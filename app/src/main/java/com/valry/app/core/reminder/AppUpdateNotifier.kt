package com.valry.app.core.reminder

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
import androidx.core.content.edit
import com.valry.app.BuildConfig
import com.valry.app.MainActivity
import com.valry.app.R
import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.i18n.pick
import com.valry.app.core.util.PlayStoreHelper
import com.valry.app.domain.update.AppReleaseInfo

object AppUpdateNotifier {
    const val CHANNEL_ID = "valry_app_updates"
    private const val NOTIFICATION_ID = 6024
    private const val REQUEST_CODE = 6024
    private const val PREFS_UPDATES = "valry_update_prefs"
    private const val KEY_LAST_NOTIFIED_TAG = "last_notified_tag"

    fun showUpdateAvailableNotification(
        context: Context,
        release: AppReleaseInfo,
        force: Boolean = false,
    ): Boolean {
        val appContext = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }

        val prefs = appContext.getSharedPreferences(PREFS_UPDATES, Context.MODE_PRIVATE)
        if (!force && prefs.getString(KEY_LAST_NOTIFIED_TAG, null) == release.tagName) {
            return false
        }

        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        val uiPrefs = appContext.getSharedPreferences("valry_ui_prefs", Context.MODE_PRIVATE)
        val lang = ValryLanguage.fromCode(uiPrefs.getString("app_language", null))

        val channel = NotificationChannel(
            CHANNEL_ID,
            lang.pick("Pembaruan Aplikasi", "App Updates"),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = lang.pick(
                "Notifikasi saat versi baru Valry tersedia",
                "Alerts when a newer version of Valry is available",
            )
        }
        manager.createNotificationChannel(channel)

        val tapIntent = if (BuildConfig.ENABLE_SELF_UPDATE) {
            Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        } else {
            PlayStoreHelper.buildNotificationIntent(appContext)
        }

        val contentIntent = PendingIntent.getActivity(
            appContext,
            REQUEST_CODE,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val summaryText = buildNotificationSummary(release, lang)
        val expandedText = buildExpandedSummary(release, summaryText)

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(
                lang.pick(
                    "Valry ${release.tagName} tersedia",
                    "Valry ${release.tagName} available",
                ),
            )
            .setContentText(summaryText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(expandedText))
            .setColor(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    ContextCompat.getColor(appContext, android.R.color.system_accent1_500)
                } else {
                    0xFF44538F.toInt()
                },
            )
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        val posted = runCatching {
            manager.notify(NOTIFICATION_ID, notification)
        }.isSuccess

        if (posted) {
            prefs.edit { putString(KEY_LAST_NOTIFIED_TAG, release.tagName) }
        }
        return posted
    }

    private fun buildNotificationSummary(release: AppReleaseInfo, lang: ValryLanguage): String {
        val fallback = if (BuildConfig.ENABLE_SELF_UPDATE) {
            lang.pick(
                "Ketuk untuk membuka Valry dan memperbarui aplikasi.",
                "Tap to open Valry and install the update.",
            )
        } else {
            lang.pick(
                "Ketuk untuk memperbarui Valry di Google Play Store.",
                "Tap to update Valry on Google Play Store.",
            )
        }
        return release.releaseNotes
            .lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
            ?.take(120)
            ?: fallback
    }

    private fun buildExpandedSummary(release: AppReleaseInfo, fallback: String): String {
        val notes = release.releaseNotes.trim()
        if (notes.isEmpty()) return fallback
        return if (notes.length <= 280) notes else "${notes.take(277).trimEnd()}..."
    }
}
