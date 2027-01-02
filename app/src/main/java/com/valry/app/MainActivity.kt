package com.valry.app

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.theme.ValryTheme
import com.valry.app.core.designsystem.theme.ValryThemeMode
import com.valry.app.core.designsystem.theme.rememberValryPreferencesController
import com.valry.app.core.i18n.pick
import com.valry.app.core.notifcapture.DraftNotificationNotifier
import com.valry.app.core.reminder.BillReminderScheduler
import com.valry.app.core.reminder.DailyReminderScheduler
import com.valry.app.core.security.AppLockBiometricHelper
import com.valry.app.core.util.AdaptiveRefreshRateManager
import com.valry.app.core.util.ValryDeepLinkActions
import com.valry.app.data.local.AppLockPreferences
import com.valry.app.data.repository.AuthStage
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.security.AppLockCrypto
import com.valry.app.ui.ValryRootScreen
import com.valry.app.ui.auth.AuthViewModel
import com.valry.app.ui.auth.ValryAuthScreen
import com.valry.app.ui.onboarding.ValryOnboardingScreen
import com.valry.app.ui.security.AppLockOverlay
import com.valry.app.ui.wallet.WalletViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    @Inject
    lateinit var appLockPreferences: AppLockPreferences

    private val pendingEditDraftIdState = mutableStateOf<Long?>(null)
    private val pendingQuickAddTypeState = mutableStateOf<TransactionType?>(null)
    private val isAppLockedState = mutableStateOf(false)
    private var backgroundedAtMillis: Long? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialLock = appLockPreferences.read()
        isAppLockedState.value = initialLock.enabled && initialLock.hasPin
        captureDeepLinkIntent(intent)
        enableEdgeToEdge()
        AdaptiveRefreshRateManager.observeAdaptiveRefreshRate(this)
        AdaptiveRefreshRateManager.applyAdaptiveRefreshRate(this)
        setContent {
            val prefsController = rememberValryPreferencesController()
            val prefs = prefsController.preferences
            val lockSettings by appLockPreferences.settingsFlow.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (prefs.themeMode) {
                ValryThemeMode.SYSTEM -> systemDark
                ValryThemeMode.LIGHT -> false
                ValryThemeMode.DARK -> true
            }
            LaunchedEffect(isDark) {
                val style = if (isDark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    )
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                window.decorView.setBackgroundColor(
                    if (isDark) 0xFF121318.toInt() else 0xFFF8F9FE.toInt(),
                )
            }
            LaunchedEffect(lockSettings.enabled) {
                if (lockSettings.enabled) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
            LaunchedEffect(prefs.dailyReminderEnabled, prefs.dailyReminderHour, prefs.dailyReminderMinute) {
                if (prefs.dailyReminderEnabled) {
                    DailyReminderScheduler.scheduleOrCancel(
                        context = this@MainActivity,
                        enabled = true,
                        hour = prefs.dailyReminderHour,
                        minute = prefs.dailyReminderMinute,
                    )
                }
            }
            LaunchedEffect(Unit) {
                BillReminderScheduler.syncScheduleAsync(this@MainActivity)
            }
            ValryTheme(
                themeMode = prefs.themeMode,
                accentSeed = prefs.accentSeed,
                dynamicColor = prefs.dynamicColorEnabled,
                language = prefs.language,
            ) {
                val authViewModel: AuthViewModel = hiltViewModel()
                val walletViewModel: WalletViewModel = hiltViewModel()
                val authStage by authViewModel.authStage.collectAsStateWithLifecycle()

                LaunchedEffect(authStage) {
                    val profile = when (val stage = authStage) {
                        is AuthStage.Authenticated -> stage.profile
                        is AuthStage.Onboarding -> stage.profile
                        is AuthStage.Unauthenticated -> null
                    }
                    if (profile != null && (
                            prefs.accountEmail != profile.email ||
                                prefs.photoUrl != profile.photoUrl ||
                                prefs.googleDefaultNickname != profile.googleDefaultNickname ||
                                prefs.displayName != profile.displayName
                            )
                    ) {
                        prefsController.onUpdateAccountIdentity(
                            profile.email,
                            profile.photoUrl,
                            profile.googleDefaultNickname,
                            profile.displayName,
                        )
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = authStage,
                        contentKey = { stage ->
                            when (stage) {
                                is AuthStage.Unauthenticated -> "auth"
                                is AuthStage.Onboarding -> "onboarding"
                                is AuthStage.Authenticated -> "root"
                            }
                        },
                        transitionSpec = {
                            fadeIn(MotionSpecs.gentleSpring()) togetherWith fadeOut(MotionSpecs.SnappySpring)
                        },
                        label = "valry_auth_stage_router",
                    ) { stage ->
                        when (stage) {
                            is AuthStage.Unauthenticated -> ValryAuthScreen(
                                viewModel = authViewModel,
                                preferencesController = prefsController,
                                canContinueLocalOffline = stage.canContinueLocalOffline,
                            )
                            is AuthStage.Onboarding -> ValryOnboardingScreen(
                                profile = stage.profile,
                                isLocalOfflineGuest = stage.isLocalOfflineGuest,
                                authViewModel = authViewModel,
                                walletViewModel = walletViewModel,
                                preferencesController = prefsController,
                            )
                            is AuthStage.Authenticated -> ValryRootScreen(
                                preferencesController = prefsController,
                                authViewModel = authViewModel,
                                pendingEditDraftId = pendingEditDraftIdState.value,
                                onPendingEditDraftConsumed = { pendingEditDraftIdState.value = null },
                                pendingQuickAddType = pendingQuickAddTypeState.value,
                                onPendingQuickAddConsumed = { pendingQuickAddTypeState.value = null },
                            )
                        }
                    }

                    val showLockOverlay = isAppLockedState.value &&
                        lockSettings.enabled &&
                        lockSettings.hasPin &&
                        authStage is AuthStage.Authenticated

                    AnimatedVisibility(
                        visible = showLockOverlay,
                        enter = fadeIn(MotionSpecs.SnappySpring),
                        exit = fadeOut(MotionSpecs.SnappySpring),
                    ) {
                        val canBiometric = AppLockBiometricHelper.canUseBiometric(this@MainActivity)
                        AppLockOverlay(
                            settings = lockSettings,
                            onVerifyPin = { pin -> appLockPreferences.verifyPin(pin) },
                            onUnlocked = { isAppLockedState.value = false },
                            onRequestBiometric = if (lockSettings.biometricEnabled && canBiometric) {
                                {
                                    AppLockBiometricHelper.authenticate(
                                        activity = this@MainActivity,
                                        title = prefs.language.pick("Buka Valry", "Unlock Valry"),
                                        subtitle = prefs.language.pick(
                                            "Verifikasi identitas untuk melanjutkan",
                                            "Verify your identity to continue",
                                        ),
                                        negativeButtonText = prefs.language.pick("Gunakan PIN", "Use PIN"),
                                        onSuccess = { isAppLockedState.value = false },
                                    )
                                }
                            } else {
                                null
                            },
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val settings = appLockPreferences.read()
        if (AppLockCrypto.shouldRelock(
                enabled = settings.enabled,
                hasPin = settings.hasPin,
                backgroundedAtMillis = backgroundedAtMillis,
                nowMillis = SystemClock.elapsedRealtime(),
                timeout = settings.timeout,
            )
        ) {
            isAppLockedState.value = true
        }
        backgroundedAtMillis = null
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            val settings = appLockPreferences.read()
            if (settings.enabled && settings.hasPin) {
                backgroundedAtMillis = SystemClock.elapsedRealtime()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureDeepLinkIntent(intent)
    }

    private fun captureDeepLinkIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.hasExtra(DraftNotificationNotifier.EXTRA_DRAFT_ID)) {
            val draftId = intent.getLongExtra(DraftNotificationNotifier.EXTRA_DRAFT_ID, -1L)
            if (draftId > 0L) {
                pendingEditDraftIdState.value = draftId
                intent.removeExtra(DraftNotificationNotifier.EXTRA_DRAFT_ID)
            }
        }
        when (intent.action) {
            ValryDeepLinkActions.ACTION_QUICK_ADD_EXPENSE -> {
                pendingQuickAddTypeState.value = TransactionType.EXPENSE
                intent.action = null
            }
            ValryDeepLinkActions.ACTION_QUICK_ADD_INCOME -> {
                pendingQuickAddTypeState.value = TransactionType.INCOME
                intent.action = null
            }
        }
    }
}
