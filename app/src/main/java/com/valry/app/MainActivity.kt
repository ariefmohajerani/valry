package com.valry.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.theme.ValryTheme
import com.valry.app.core.designsystem.theme.ValryThemeMode
import com.valry.app.core.designsystem.theme.rememberValryPreferencesController
import com.valry.app.core.notifcapture.DraftNotificationNotifier
import com.valry.app.core.reminder.DailyReminderScheduler
import com.valry.app.core.util.AdaptiveRefreshRateManager
import com.valry.app.core.util.ValryDeepLinkActions
import com.valry.app.data.repository.AuthStage
import com.valry.app.domain.model.TransactionType
import com.valry.app.ui.ValryRootScreen
import com.valry.app.ui.auth.AuthViewModel
import com.valry.app.ui.auth.ValryAuthScreen
import com.valry.app.ui.onboarding.ValryOnboardingScreen
import com.valry.app.ui.wallet.WalletViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val pendingEditDraftIdState = mutableStateOf<Long?>(null)
    private val pendingQuickAddTypeState = mutableStateOf<TransactionType?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        captureDeepLinkIntent(intent)
        enableEdgeToEdge()
        AdaptiveRefreshRateManager.observeAdaptiveRefreshRate(this)
        AdaptiveRefreshRateManager.applyAdaptiveRefreshRate(this)
        setContent {
            val prefsController = rememberValryPreferencesController()
            val prefs = prefsController.preferences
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
