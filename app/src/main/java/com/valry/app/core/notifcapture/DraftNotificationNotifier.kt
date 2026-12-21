package com.valry.app.core.notifcapture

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
import com.valry.app.MainActivity
import com.valry.app.R
import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.i18n.pick
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.notifcapture.DetectedTransactionDraft
import com.valry.app.domain.notifcapture.TransferPairCandidate
import com.valry.app.domain.wallet.WalletBalanceCheck

object DraftNotificationNotifier {
    const val CHANNEL_ID = "valry_detected_transactions"

    const val ACTION_SAVE_DRAFT = "com.valry.app.ACTION_SAVE_DETECTED_DRAFT"
    const val ACTION_DISMISS_DRAFT = "com.valry.app.ACTION_DISMISS_DETECTED_DRAFT"
    const val ACTION_MERGE_TRANSFER = "com.valry.app.ACTION_MERGE_DETECTED_TRANSFER"
    const val ACTION_EDIT_DRAFT = "com.valry.app.ACTION_EDIT_DETECTED_DRAFT"

    const val EXTRA_DRAFT_ID = "extra_detected_draft_id"
    const val EXTRA_OUTFLOW_DRAFT_ID = "extra_outflow_draft_id"
    const val EXTRA_INFLOW_DRAFT_ID = "extra_inflow_draft_id"

    private const val NOTIFICATION_BASE_ID = 71000

    fun notificationIdFor(draftId: Long): Int =
        NOTIFICATION_BASE_ID + (kotlin.math.abs(draftId) % 10000L).toInt()

    fun cancelDraftNotification(context: Context, draftId: Long) {
        val manager = context.applicationContext
            .getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        manager.cancel(notificationIdFor(draftId))
    }

    fun showDetectedDraftNotification(
        context: Context,
        draft: DetectedTransactionDraft,
        transferPair: TransferPairCandidate? = null,
    ): Boolean {
        val appContext = context.applicationContext
        if (!canPostNotifications(appContext)) return false
        val manager = ensureChannel(appContext) ?: return false
        val lang = readLanguage(appContext)

        val formattedAmount = CurrencyFormatter.formatRupiah(draft.amount)
        val requestBase = (kotlin.math.abs(draft.id) % 10000L).toInt() * 10

        val editIntent = Intent(appContext, MainActivity::class.java).apply {
            action = ACTION_EDIT_DRAFT
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_DRAFT_ID, draft.id)
        }
        val editPendingIntent = PendingIntent.getActivity(
            appContext,
            requestBase + 2,
            editIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val dismissIntent = Intent(appContext, DraftNotificationActionReceiver::class.java).apply {
            action = ACTION_DISMISS_DRAFT
            putExtra(EXTRA_DRAFT_ID, draft.id)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestBase + 3,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setColor(accentColor(appContext))
            .setContentIntent(editPendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        if (transferPair != null) {
            val fromApp = transferPair.outflowDraft.sourceAppName
            val toApp = transferPair.inflowDraft.sourceAppName
            val pairAmount = CurrencyFormatter.formatRupiah(transferPair.amount)
            builder.setContentTitle(
                lang.pick(
                    "Terdeteksi transfer $pairAmount",
                    "Transfer detected $pairAmount",
                ),
            )
            builder.setContentText(
                if (transferPair.adminFee > 0L) {
                    val feeText = CurrencyFormatter.formatRupiah(transferPair.adminFee)
                    lang.pick(
                        "$fromApp ke $toApp (admin $feeText) · Ketuk untuk gabung jadi Transfer",
                        "$fromApp to $toApp ($feeText fee) · Tap to merge as Transfer",
                    )
                } else {
                    lang.pick(
                        "$fromApp ke $toApp · Ketuk untuk gabung jadi Transfer",
                        "$fromApp to $toApp · Tap to merge as Transfer",
                    )
                },
            )

            val mergeIntent = Intent(appContext, DraftNotificationActionReceiver::class.java).apply {
                action = ACTION_MERGE_TRANSFER
                putExtra(EXTRA_OUTFLOW_DRAFT_ID, transferPair.outflowDraft.id)
                putExtra(EXTRA_INFLOW_DRAFT_ID, transferPair.inflowDraft.id)
            }
            val mergePendingIntent = PendingIntent.getBroadcast(
                appContext,
                requestBase + 4,
                mergeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(
                0,
                lang.pick("Gabung Transfer", "Merge Transfer"),
                mergePendingIntent,
            )
        } else {
            val typeLabel = if (draft.type == TransactionType.EXPENSE) {
                lang.pick("pengeluaran", "expense")
            } else {
                lang.pick("pemasukan", "income")
            }
            builder.setContentTitle(
                lang.pick(
                    "Terdeteksi $typeLabel $formattedAmount",
                    "Detected $typeLabel $formattedAmount",
                ),
            )
            builder.setContentText("${draft.sourceAppName} · ${draft.merchantOrTitle}")

            val saveIntent = Intent(appContext, DraftNotificationActionReceiver::class.java).apply {
                action = ACTION_SAVE_DRAFT
                putExtra(EXTRA_DRAFT_ID, draft.id)
            }
            val savePendingIntent = PendingIntent.getBroadcast(
                appContext,
                requestBase + 1,
                saveIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, lang.pick("Simpan", "Save"), savePendingIntent)
        }

        builder.addAction(0, lang.pick("Edit", "Edit"), editPendingIntent)
        builder.addAction(0, lang.pick("Abaikan", "Dismiss"), dismissPendingIntent)

        return runCatching {
            manager.notify(notificationIdFor(draft.id), builder.build())
        }.isSuccess
    }

    fun showAutoSavedNotification(
        context: Context,
        draft: DetectedTransactionDraft,
    ): Boolean {
        val appContext = context.applicationContext
        if (!canPostNotifications(appContext)) return false
        val manager = ensureChannel(appContext) ?: return false
        val lang = readLanguage(appContext)
        val formattedAmount = CurrencyFormatter.formatRupiah(draft.amount)

        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            appContext,
            notificationIdFor(draft.id),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setColor(accentColor(appContext))
            .setContentTitle(
                lang.pick(
                    "Tercatat otomatis $formattedAmount",
                    "Auto-saved $formattedAmount",
                ),
            )
            .setContentText("${draft.sourceAppName} · ${draft.merchantOrTitle}")
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        return runCatching {
            manager.notify(notificationIdFor(draft.id), notification)
        }.isSuccess
    }

    fun showInsufficientBalanceNotification(
        context: Context,
        draft: DetectedTransactionDraft,
        check: WalletBalanceCheck.InsufficientBalance,
    ): Boolean {
        val appContext = context.applicationContext
        if (!canPostNotifications(appContext)) return false
        val manager = ensureChannel(appContext) ?: return false
        val lang = readLanguage(appContext)

        val formattedAmount = CurrencyFormatter.formatRupiah(draft.amount)
        val available = CurrencyFormatter.formatRupiah(check.availableBalance)

        val editIntent = Intent(appContext, MainActivity::class.java).apply {
            action = ACTION_EDIT_DRAFT
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_DRAFT_ID, draft.id)
        }
        val editPendingIntent = PendingIntent.getActivity(
            appContext,
            notificationIdFor(draft.id) + 1,
            editIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setColor(accentColor(appContext))
            .setContentTitle(
                lang.pick(
                    "Draft $formattedAmount perlu dicek",
                    "Draft $formattedAmount needs review",
                ),
            )
            .setContentText(
                lang.pick(
                    "Saldo ${check.walletName} ($available) kurang. Ketuk untuk pilih dompet.",
                    "${check.walletName} balance ($available) is too low. Tap to pick a wallet.",
                ),
            )
            .setContentIntent(editPendingIntent)
            .setAutoCancel(true)
            .build()

        return runCatching {
            manager.notify(notificationIdFor(draft.id), notification)
        }.isSuccess
    }

    private fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun ensureChannel(context: Context): NotificationManager? {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return null
        val lang = readLanguage(context)
        val channel = NotificationChannel(
            CHANNEL_ID,
            lang.pick("Transaksi Terdeteksi", "Detected Transactions"),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = lang.pick(
                "Draft transaksi yang terdeteksi lokal dari notifikasi bank & e-wallet pilihanmu",
                "Transaction drafts detected locally from your chosen bank & e-wallet notifications",
            )
        }
        manager.createNotificationChannel(channel)
        return manager
    }

    private fun readLanguage(context: Context): ValryLanguage {
        val uiPrefs = context.getSharedPreferences("valry_ui_prefs", Context.MODE_PRIVATE)
        return ValryLanguage.fromCode(uiPrefs.getString("app_language", null))
    }

    private fun accentColor(context: Context): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.getColor(context, android.R.color.system_accent1_500)
        } else {
            0xFF44538F.toInt()
        }
}
