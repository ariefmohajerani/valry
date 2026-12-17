package com.valry.app.core.util

import android.content.BroadcastReceiver
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.Display
import android.view.View
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

data class DisplayModeCandidate(
    val modeId: Int,
    val physicalWidth: Int,
    val physicalHeight: Int,
    val refreshRate: Float,
)

object AdaptiveRefreshRateManager {

    private val refreshRateSettingKeys = listOf(
        "peak_refresh_rate",
        "user_refresh_rate",
        "miui_refresh_rate",
    )

    internal fun selectAdaptiveDisplayModeId(
        activeMode: DisplayModeCandidate,
        supportedModes: List<DisplayModeCandidate>,
        isPowerSaveMode: Boolean,
        userMaxRefreshRateHz: Float?,
    ): Int {
        if (isPowerSaveMode) return 0
        if (userMaxRefreshRateHz != null && userMaxRefreshRateHz.isFinite() && userMaxRefreshRateHz in 45f..62f) {
            return 0
        }

        val sameResModes = supportedModes.filter {
            it.physicalWidth == activeMode.physicalWidth &&
                it.physicalHeight == activeMode.physicalHeight
        }
        if (sameResModes.size <= 1) return 0

        val pool = if (userMaxRefreshRateHz != null && userMaxRefreshRateHz.isFinite() && userMaxRefreshRateHz > 62f) {
            sameResModes.filter { it.refreshRate <= userMaxRefreshRateHz + 1.5f }.ifEmpty { sameResModes }
        } else {
            sameResModes
        }

        val best = pool.maxByOrNull { it.refreshRate } ?: return 0
        return if (best.refreshRate > 62f) best.modeId else 0
    }

    internal fun readUserRefreshRateCapHz(contentResolver: ContentResolver): Float? {
        for (key in refreshRateSettingKeys) {
            val value = runCatching { Settings.System.getFloat(contentResolver, key) }.getOrNull()
            if (value != null && value.isFinite() && value in 45f..360f) {
                return value
            }
        }
        return null
    }

    fun applyAdaptiveRefreshRate(activity: ComponentActivity) {
        val display: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.display
        } else {
            @Suppress("DEPRECATION")
            activity.windowManager?.defaultDisplay
        }
        if (display == null) return

        val powerManager = activity.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isPowerSaveMode = powerManager?.isPowerSaveMode == true
        val userCapHz = readUserRefreshRateCapHz(activity.contentResolver)

        val activeMode = display.mode.toCandidate()
        val supportedModes = display.supportedModes.map { it.toCandidate() }
        val targetModeId = selectAdaptiveDisplayModeId(
            activeMode = activeMode,
            supportedModes = supportedModes,
            isPowerSaveMode = isPowerSaveMode,
            userMaxRefreshRateHz = userCapHz,
        )

        val window = activity.window ?: return
        val lp = window.attributes
        if (lp.preferredDisplayModeId != targetModeId) {
            lp.preferredDisplayModeId = targetModeId
            window.attributes = lp
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            window.frameRateBoostOnTouchEnabled = true
            val allowHigh = !isPowerSaveMode && (userCapHz == null || userCapHz > 62f)
            window.decorView.requestedFrameRate = if (allowHigh) {
                View.REQUESTED_FRAME_RATE_CATEGORY_HIGH
            } else {
                View.REQUESTED_FRAME_RATE_CATEGORY_DEFAULT
            }
        }
    }

    fun observeAdaptiveRefreshRate(activity: ComponentActivity) {
        val displayManager = activity.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val mainHandler = Handler(Looper.getMainLooper())
        var isRegistered = false

        val displayListener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) {
                applyAdaptiveRefreshRate(activity)
            }

            override fun onDisplayRemoved(displayId: Int) = Unit

            override fun onDisplayChanged(displayId: Int) {
                applyAdaptiveRefreshRate(activity)
            }
        }

        val powerSaveReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                applyAdaptiveRefreshRate(activity)
            }
        }

        activity.lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) {
                    applyAdaptiveRefreshRate(activity)
                    if (!isRegistered) {
                        displayManager?.registerDisplayListener(displayListener, mainHandler)
                        val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
                        ContextCompat.registerReceiver(
                            activity,
                            powerSaveReceiver,
                            filter,
                            ContextCompat.RECEIVER_NOT_EXPORTED,
                        )
                        isRegistered = true
                    }
                }

                override fun onResume(owner: LifecycleOwner) {
                    applyAdaptiveRefreshRate(activity)
                }

                override fun onStop(owner: LifecycleOwner) {
                    if (isRegistered) {
                        runCatching { displayManager?.unregisterDisplayListener(displayListener) }
                        runCatching { activity.unregisterReceiver(powerSaveReceiver) }
                        isRegistered = false
                    }
                }
            },
        )
    }

    private fun Display.Mode.toCandidate(): DisplayModeCandidate = DisplayModeCandidate(
        modeId = modeId,
        physicalWidth = physicalWidth,
        physicalHeight = physicalHeight,
        refreshRate = refreshRate,
    )
}
