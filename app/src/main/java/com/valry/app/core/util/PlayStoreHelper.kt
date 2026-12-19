package com.valry.app.core.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

object PlayStoreHelper {
    const val APP_PACKAGE_NAME = "com.valry.app"
    const val MARKET_URL = "market://details?id=$APP_PACKAGE_NAME"
    const val WEB_URL = "https://play.google.com/store/apps/details?id=$APP_PACKAGE_NAME"

    fun openPlayStoreListing(context: Context): Result<Unit> {
        val marketIntent = Intent(Intent.ACTION_VIEW, MARKET_URL.toUri()).apply {
            setPackage("com.android.vending")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            try {
                context.startActivity(marketIntent)
            } catch (_: ActivityNotFoundException) {
                val webIntent = buildWebListingIntent()
                context.startActivity(webIntent)
            }
        }
    }

    fun buildNotificationIntent(context: Context): Intent {
        val marketIntent = Intent(Intent.ACTION_VIEW, MARKET_URL.toUri()).apply {
            setPackage("com.android.vending")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (marketIntent.resolveActivity(context.packageManager) != null) {
            marketIntent
        } else {
            buildWebListingIntent()
        }
    }

    private fun buildWebListingIntent(): Intent {
        return Intent(Intent.ACTION_VIEW, WEB_URL.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
