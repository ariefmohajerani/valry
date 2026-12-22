package com.valry.app.core.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.core.content.edit
import com.valry.app.MainActivity
import com.valry.app.R
import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.core.util.ValryDeepLinkActions
import com.valry.app.data.local.dao.CategoryDao
import com.valry.app.data.local.dao.TransactionDao
import com.valry.app.data.local.dao.WalletDao
import com.valry.app.domain.widget.computeWidgetSnapshot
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
interface ValryWidgetEntryPoint {
    fun walletDao(): WalletDao
    fun transactionDao(): TransactionDao
    fun categoryDao(): CategoryDao
}

object ValryWidgetUpdater {
    const val ACTION_TOGGLE_WIDGET_PRIVACY = "com.valry.app.ACTION_TOGGLE_WIDGET_PRIVACY"

    private const val UI_PREFS_NAME = "valry_ui_prefs"
    private const val KEY_HIDE_WALLET_BALANCE = "hide_wallet_balance"
    private const val KEY_APP_LANGUAGE = "app_language"

    fun requestUpdate(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val component = ComponentName(appContext, ValryWidgetProvider::class.java)
        val ids = manager.getAppWidgetIds(component)
        if (ids.isEmpty()) return
        val intent = Intent(appContext, ValryWidgetProvider::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        }
        appContext.sendBroadcast(intent)
    }

    internal fun togglePrivacyPref(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(UI_PREFS_NAME, Context.MODE_PRIVATE)
        val next = !prefs.getBoolean(KEY_HIDE_WALLET_BALANCE, false)
        prefs.edit { putBoolean(KEY_HIDE_WALLET_BALANCE, next) }
        return next
    }

    internal fun readHideBalance(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(UI_PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_HIDE_WALLET_BALANCE, false)
    }

    internal fun readLanguage(context: Context): ValryLanguage {
        val prefs = context.applicationContext.getSharedPreferences(UI_PREFS_NAME, Context.MODE_PRIVATE)
        return ValryLanguage.fromCode(prefs.getString(KEY_APP_LANGUAGE, null))
    }
}

class ValryWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        if (appWidgetIds.isEmpty()) return
        refreshWidgetsAsync(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent?) {
        super.onReceive(context, intent)
        if (intent?.action == ValryWidgetUpdater.ACTION_TOGGLE_WIDGET_PRIVACY) {
            ValryWidgetUpdater.togglePrivacyPref(context)
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(ComponentName(appContext, ValryWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                refreshWidgetsAsync(appContext, manager, ids)
            }
        }
    }

    private fun refreshWidgetsAsync(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val entryPoint = EntryPointAccessors.fromApplication(
                    appContext,
                    ValryWidgetEntryPoint::class.java,
                )
                val wallets = entryPoint.walletDao().getAllSnapshot()
                val transactions = entryPoint.transactionDao().getAllEntitiesSnapshot()
                val categories = entryPoint.categoryDao().getAllSnapshot()
                val snapshot = computeWidgetSnapshot(
                    wallets = wallets,
                    transactions = transactions,
                    todayEpochDay = LocalDate.now().toEpochDay(),
                    hideBalance = ValryWidgetUpdater.readHideBalance(appContext),
                    language = ValryWidgetUpdater.readLanguage(appContext),
                    categories = categories,
                )
                val views = buildRemoteViews(appContext, snapshot)
                for (widgetId in appWidgetIds) {
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } catch (_: Throwable) {
                // Keep previous widget render if Room is unavailable during cold boot.
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun buildRemoteViews(
        context: Context,
        snapshot: com.valry.app.domain.widget.ValryWidgetSnapshot,
    ): RemoteViews {
        val isEn = snapshot.language == ValryLanguage.ENGLISH
        val views = RemoteViews(context.packageName, R.layout.widget_valry_summary)

        views.setTextViewText(
            R.id.widget_label_title,
            if (isEn) "Total Balance" else "Total Saldo",
        )
        views.setTextViewText(
            R.id.widget_today_label,
            if (isEn) "Today" else "Hari ini",
        )
        views.setTextViewText(
            R.id.widget_btn_expense,
            if (isEn) "+ Expense" else "+ Pengeluaran",
        )
        views.setTextViewText(
            R.id.widget_btn_income,
            if (isEn) "+ Income" else "+ Pemasukan",
        )

        if (snapshot.hideBalance) {
            views.setTextViewText(R.id.widget_total_balance, "Rp ••••••")
            views.setTextViewText(R.id.widget_today_income, "+••••")
            views.setTextViewText(R.id.widget_today_expense, "-••••")
            views.setImageViewResource(R.id.widget_btn_privacy, R.drawable.ic_widget_visibility_off)
        } else {
            views.setTextViewText(
                R.id.widget_total_balance,
                CurrencyFormatter.formatRupiah(snapshot.totalBalance),
            )
            views.setTextViewText(
                R.id.widget_today_income,
                "+${CurrencyFormatter.formatCompactRupiah(snapshot.todayIncome)}",
            )
            views.setTextViewText(
                R.id.widget_today_expense,
                "-${CurrencyFormatter.formatCompactRupiah(snapshot.todayExpense)}",
            )
            views.setImageViewResource(R.id.widget_btn_privacy, R.drawable.ic_widget_visibility)
        }

        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        views.setOnClickPendingIntent(
            R.id.widget_root,
            PendingIntent.getActivity(context, REQ_OPEN_APP, openAppIntent, flags),
        )

        val expenseIntent = Intent(context, MainActivity::class.java).apply {
            action = ValryDeepLinkActions.ACTION_QUICK_ADD_EXPENSE
            this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        views.setOnClickPendingIntent(
            R.id.widget_btn_expense,
            PendingIntent.getActivity(context, REQ_QUICK_EXPENSE, expenseIntent, flags),
        )

        val incomeIntent = Intent(context, MainActivity::class.java).apply {
            action = ValryDeepLinkActions.ACTION_QUICK_ADD_INCOME
            this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        views.setOnClickPendingIntent(
            R.id.widget_btn_income,
            PendingIntent.getActivity(context, REQ_QUICK_INCOME, incomeIntent, flags),
        )

        val togglePrivacyIntent = Intent(context, ValryWidgetProvider::class.java).apply {
            action = ValryWidgetUpdater.ACTION_TOGGLE_WIDGET_PRIVACY
        }
        views.setOnClickPendingIntent(
            R.id.widget_btn_privacy,
            PendingIntent.getBroadcast(context, REQ_TOGGLE_PRIVACY, togglePrivacyIntent, flags),
        )

        return views
    }

    companion object {
        private const val REQ_OPEN_APP = 7101
        private const val REQ_QUICK_EXPENSE = 7102
        private const val REQ_QUICK_INCOME = 7103
        private const val REQ_TOGGLE_PRIVACY = 7104
    }
}
