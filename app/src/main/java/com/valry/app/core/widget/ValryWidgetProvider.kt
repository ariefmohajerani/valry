package com.valry.app.core.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.edit
import com.valry.app.MainActivity
import com.valry.app.R
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.core.util.ValryDeepLinkActions
import com.valry.app.data.local.dao.CategoryDao
import com.valry.app.data.local.dao.TransactionDao
import com.valry.app.data.local.dao.WalletDao
import com.valry.app.domain.widget.ValryWidgetSnapshot
import com.valry.app.domain.widget.WidgetLayoutMode
import com.valry.app.domain.widget.computeWidgetSnapshot
import com.valry.app.domain.widget.resolveWidgetLayoutMode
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

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        refreshWidgetsAsync(context, appWidgetManager, intArrayOf(appWidgetId))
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
                for (widgetId in appWidgetIds) {
                    val views = buildResponsiveRemoteViews(appContext, appWidgetManager, widgetId, snapshot)
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } catch (_: Throwable) {
                // Keep previous widget render if Room is unavailable during cold boot.
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun buildResponsiveRemoteViews(
        context: Context,
        appWidgetManager: AppWidgetManager,
        widgetId: Int,
        snapshot: ValryWidgetSnapshot,
    ): RemoteViews {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val viewMapping = mapOf(
                SizeF(110f, 40f) to buildRemoteViewsForMode(context, snapshot, WidgetLayoutMode.COMPACT_2X1),
                SizeF(110f, 110f) to buildRemoteViewsForMode(context, snapshot, WidgetLayoutMode.SQUARE_2X2),
                SizeF(250f, 40f) to buildRemoteViewsForMode(context, snapshot, WidgetLayoutMode.WIDE_4X1),
                SizeF(250f, 110f) to buildRemoteViewsForMode(context, snapshot, WidgetLayoutMode.STANDARD_4X2),
                SizeF(250f, 195f) to buildRemoteViewsForMode(context, snapshot, WidgetLayoutMode.EXPANDED_4X3),
            )
            return RemoteViews(viewMapping)
        }
        val options = appWidgetManager.getAppWidgetOptions(widgetId)
        val rawWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        val rawHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
        val minWidthDp = if (rawWidth > 0) rawWidth else 250
        val minHeightDp = if (rawHeight > 0) rawHeight else 110
        return buildRemoteViewsForMode(context, snapshot, resolveWidgetLayoutMode(minWidthDp, minHeightDp))
    }

    private fun buildRemoteViewsForMode(
        context: Context,
        snapshot: ValryWidgetSnapshot,
        mode: WidgetLayoutMode,
    ): RemoteViews {
        val isEn = snapshot.language == ValryLanguage.ENGLISH
        val isNight = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val layoutRes = when (mode) {
            WidgetLayoutMode.COMPACT_2X1 -> R.layout.widget_valry_compact_2x1
            WidgetLayoutMode.WIDE_4X1 -> R.layout.widget_valry_wide_4x1
            WidgetLayoutMode.SQUARE_2X2 -> R.layout.widget_valry_square_2x2
            WidgetLayoutMode.STANDARD_4X2 -> R.layout.widget_valry_summary
            WidgetLayoutMode.EXPANDED_4X3 -> R.layout.widget_valry_expanded_4x3
        }
        val views = RemoteViews(context.packageName, layoutRes)
        val hasFullLabels = mode == WidgetLayoutMode.STANDARD_4X2 || mode == WidgetLayoutMode.EXPANDED_4X3
        val hasTodayRow = mode == WidgetLayoutMode.SQUARE_2X2 || hasFullLabels
        val hasIncomeButton = mode != WidgetLayoutMode.COMPACT_2X1

        views.setTextViewText(
            R.id.widget_label_title,
            if (isEn) "Total Balance" else "Total Saldo",
        )
        views.setTextViewText(
            R.id.widget_btn_expense,
            if (hasFullLabels) {
                if (isEn) "+ Expense" else "+ Pengeluaran"
            } else {
                "-"
            },
        )
        if (hasIncomeButton) {
            views.setTextViewText(
                R.id.widget_btn_income,
                if (hasFullLabels) {
                    if (isEn) "+ Income" else "+ Pemasukan"
                } else {
                    "+"
                },
            )
        }
        if (hasFullLabels) {
            views.setTextViewText(
                R.id.widget_today_label,
                if (isEn) "Today" else "Hari ini",
            )
        }

        if (snapshot.hideBalance) {
            views.setTextViewText(R.id.widget_total_balance, "Rp \u2022\u2022\u2022\u2022\u2022\u2022")
            views.setImageViewResource(R.id.widget_btn_privacy, R.drawable.ic_widget_visibility_off)
            if (hasTodayRow) {
                views.setTextViewText(R.id.widget_today_income, "+\u2022\u2022\u2022\u2022")
                views.setTextViewText(R.id.widget_today_expense, "-\u2022\u2022\u2022\u2022")
            }
        } else {
            views.setTextViewText(
                R.id.widget_total_balance,
                CurrencyFormatter.formatRupiah(snapshot.totalBalance),
            )
            views.setImageViewResource(R.id.widget_btn_privacy, R.drawable.ic_widget_visibility)
            if (hasTodayRow) {
                views.setTextViewText(
                    R.id.widget_today_income,
                    "+${CurrencyFormatter.formatCompactRupiah(snapshot.todayIncome)}",
                )
                views.setTextViewText(
                    R.id.widget_today_expense,
                    "-${CurrencyFormatter.formatCompactRupiah(snapshot.todayExpense)}",
                )
            }
        }

        if (mode == WidgetLayoutMode.EXPANDED_4X3) {
            views.setTextViewText(
                R.id.widget_wallets_title,
                if (isEn) "Top Wallets" else "Dompet Utama",
            )
            if (snapshot.topWallets.isEmpty()) {
                views.setViewVisibility(R.id.widget_wallets_container, View.GONE)
            } else {
                views.setViewVisibility(R.id.widget_wallets_container, View.VISIBLE)
                val rowIds = intArrayOf(R.id.widget_wallet_row_1, R.id.widget_wallet_row_2, R.id.widget_wallet_row_3)
                val dotIds = intArrayOf(R.id.widget_wallet_dot_1, R.id.widget_wallet_dot_2, R.id.widget_wallet_dot_3)
                val nameIds = intArrayOf(R.id.widget_wallet_name_1, R.id.widget_wallet_name_2, R.id.widget_wallet_name_3)
                val balanceIds = intArrayOf(R.id.widget_wallet_balance_1, R.id.widget_wallet_balance_2, R.id.widget_wallet_balance_3)
                for (index in rowIds.indices) {
                    val wallet = snapshot.topWallets.getOrNull(index)
                    if (wallet == null) {
                        views.setViewVisibility(rowIds[index], View.GONE)
                    } else {
                        views.setViewVisibility(rowIds[index], View.VISIBLE)
                        val dotColor = CategoryCatalog.colorFor(wallet.colorKey).accent(isNight).toArgb()
                        views.setInt(dotIds[index], "setColorFilter", dotColor)
                        views.setTextViewText(nameIds[index], wallet.name)
                        val balanceText = if (snapshot.hideBalance) {
                            "Rp \u2022\u2022\u2022\u2022"
                        } else {
                            CurrencyFormatter.formatCompactRupiah(wallet.balance)
                        }
                        views.setTextViewText(balanceIds[index], balanceText)
                    }
                }
            }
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

        if (hasIncomeButton) {
            val incomeIntent = Intent(context, MainActivity::class.java).apply {
                action = ValryDeepLinkActions.ACTION_QUICK_ADD_INCOME
                this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            views.setOnClickPendingIntent(
                R.id.widget_btn_income,
                PendingIntent.getActivity(context, REQ_QUICK_INCOME, incomeIntent, flags),
            )
        }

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
