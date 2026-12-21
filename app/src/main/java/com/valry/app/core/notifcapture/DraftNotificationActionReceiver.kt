package com.valry.app.core.notifcapture

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.valry.app.MainActivity
import com.valry.app.data.repository.DraftApprovalResult
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DraftNotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val appContext = context.applicationContext
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val entryPoint = EntryPointAccessors.fromApplication(
                    appContext,
                    NotificationCaptureEntryPoint::class.java,
                )
                val repo = entryPoint.notificationDraftRepository()

                when (action) {
                    DraftNotificationNotifier.ACTION_SAVE_DRAFT -> {
                        val draftId = intent.getLongExtra(DraftNotificationNotifier.EXTRA_DRAFT_ID, -1L)
                        if (draftId <= 0L) return@launch
                        when (val result = repo.approveDraft(draftId)) {
                            is DraftApprovalResult.Saved,
                            DraftApprovalResult.AlreadyRecorded,
                            DraftApprovalResult.NotFound,
                            -> DraftNotificationNotifier.cancelDraftNotification(appContext, draftId)
                            is DraftApprovalResult.InsufficientBalance -> {
                                val draft = repo.getDraftById(draftId)
                                if (draft != null) {
                                    DraftNotificationNotifier.showInsufficientBalanceNotification(
                                        context = appContext,
                                        draft = draft,
                                        check = result.check,
                                    )
                                }
                            }
                        }
                    }

                    DraftNotificationNotifier.ACTION_DISMISS_DRAFT -> {
                        val draftId = intent.getLongExtra(DraftNotificationNotifier.EXTRA_DRAFT_ID, -1L)
                        if (draftId <= 0L) return@launch
                        repo.dismissDraft(draftId)
                        DraftNotificationNotifier.cancelDraftNotification(appContext, draftId)
                    }

                    DraftNotificationNotifier.ACTION_MERGE_TRANSFER -> {
                        val outflowId = intent.getLongExtra(DraftNotificationNotifier.EXTRA_OUTFLOW_DRAFT_ID, -1L)
                        val inflowId = intent.getLongExtra(DraftNotificationNotifier.EXTRA_INFLOW_DRAFT_ID, -1L)
                        if (outflowId <= 0L || inflowId <= 0L) return@launch
                        when (val result = repo.mergeTransferPair(outflowId, inflowId)) {
                            is DraftApprovalResult.Saved,
                            DraftApprovalResult.AlreadyRecorded,
                            -> {
                                DraftNotificationNotifier.cancelDraftNotification(appContext, outflowId)
                                DraftNotificationNotifier.cancelDraftNotification(appContext, inflowId)
                            }
                            is DraftApprovalResult.InsufficientBalance -> {
                                val draft = repo.getDraftById(outflowId)
                                if (draft != null) {
                                    DraftNotificationNotifier.showInsufficientBalanceNotification(
                                        context = appContext,
                                        draft = draft,
                                        check = result.check,
                                    )
                                }
                            }
                            DraftApprovalResult.NotFound -> {
                                // Open app so user can pick distinct source/destination wallets.
                                val openIntent = Intent(appContext, MainActivity::class.java).apply {
                                    this.action = DraftNotificationNotifier.ACTION_EDIT_DRAFT
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                                    putExtra(DraftNotificationNotifier.EXTRA_DRAFT_ID, outflowId)
                                }
                                appContext.startActivity(openIntent)
                            }
                        }
                    }
                }
            } catch (_: Throwable) {
                // Keep receiver safe; draft remains PENDING inside the in-app Draft Queue.
            } finally {
                pendingResult.finish()
            }
        }
    }
}
