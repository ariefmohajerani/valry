package com.valry.app.core.designsystem.theme

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.i18n.LocalValryLanguage
import com.valry.app.core.i18n.ValryLanguage

private const val PREFS_NAME = "valry_ui_prefs"
private const val KEY_DYNAMIC_COLOR = "dynamic_color"
private const val KEY_THEME_MODE = "theme_mode"
private const val KEY_ACCENT_SEED = "accent_seed"
private const val KEY_DISPLAY_NAME = "display_name"
private const val KEY_PHOTO_URL = "photo_url"
private const val KEY_ACCOUNT_EMAIL = "account_email"
private const val KEY_GOOGLE_NICKNAME = "google_default_nickname"
private const val KEY_HIDE_WALLET_BALANCE = "hide_wallet_balance"
private const val KEY_AUTO_HIDE_ON_LAUNCH = "auto_hide_on_launch"
private const val KEY_GLASS_INTENSITY = "glass_intensity"
private const val KEY_APP_LANGUAGE = "app_language"
private const val KEY_DAILY_REMINDER_ENABLED = "daily_reminder_enabled"
private const val KEY_DAILY_REMINDER_HOUR = "daily_reminder_hour"
private const val KEY_DAILY_REMINDER_MINUTE = "daily_reminder_minute"

const val DEFAULT_GLASS_INTENSITY = 0.78f

@Immutable
data class ValryUiPreferences(
    val dynamicColorEnabled: Boolean = false,
    val themeMode: ValryThemeMode = ValryThemeMode.SYSTEM,
    val accentSeed: ValryAccentSeed = ValryAccentSeed.INDIGO,
    val displayName: String = "",
    val photoUrl: String = "",
    val accountEmail: String = "",
    val googleDefaultNickname: String = "",
    val hideWalletBalance: Boolean = false,
    val autoHideOnLaunch: Boolean = false,
    val glassIntensity: Float = DEFAULT_GLASS_INTENSITY,
    val language: ValryLanguage = ValryLanguage.INDONESIAN,
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderHour: Int = 20,
    val dailyReminderMinute: Int = 0,
)

@Immutable
data class ValryPreferencesController(
    val preferences: ValryUiPreferences,
    val onToggleDynamicColor: (Boolean) -> Unit,
    val onSelectThemeMode: (ValryThemeMode) -> Unit,
    val onSelectAccentSeed: (ValryAccentSeed) -> Unit,
    val onUpdateDisplayName: (String) -> Unit,
    val onUpdateAccountIdentity: (email: String, photoUrl: String, googleNickname: String, resolvedDisplayName: String) -> Unit,
    val onClearAccountIdentity: () -> Unit,
    val onToggleHideWalletBalance: (Boolean) -> Unit,
    val onToggleAutoHideOnLaunch: (Boolean) -> Unit,
    val onUpdateGlassIntensity: (Float) -> Unit,
    val onSelectLanguage: (ValryLanguage) -> Unit,
    val onUpdateDailyReminder: (Boolean, Int, Int) -> Unit,
)

@Composable
fun rememberValryPreferencesController(): ValryPreferencesController {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    var state by remember(prefs) {
        val autoHide = prefs.getBoolean(KEY_AUTO_HIDE_ON_LAUNCH, false)
        val initialHide = if (autoHide) true else prefs.getBoolean(KEY_HIDE_WALLET_BALANCE, false)
        mutableStateOf(
            ValryUiPreferences(
                dynamicColorEnabled = prefs.getBoolean(KEY_DYNAMIC_COLOR, false),
                themeMode = ValryThemeMode.entries.firstOrNull {
                    it.name == prefs.getString(KEY_THEME_MODE, null)
                } ?: ValryThemeMode.SYSTEM,
                accentSeed = ValryAccentSeed.fromKey(prefs.getString(KEY_ACCENT_SEED, null)),
                displayName = prefs.getString(KEY_DISPLAY_NAME, "").orEmpty(),
                photoUrl = prefs.getString(KEY_PHOTO_URL, "").orEmpty(),
                accountEmail = prefs.getString(KEY_ACCOUNT_EMAIL, "").orEmpty(),
                googleDefaultNickname = prefs.getString(KEY_GOOGLE_NICKNAME, "").orEmpty(),
                hideWalletBalance = initialHide,
                autoHideOnLaunch = autoHide,
                glassIntensity = prefs.getFloat(KEY_GLASS_INTENSITY, DEFAULT_GLASS_INTENSITY).coerceIn(0f, 1f),
                language = ValryLanguage.fromCode(prefs.getString(KEY_APP_LANGUAGE, null)),
                dailyReminderEnabled = prefs.getBoolean(KEY_DAILY_REMINDER_ENABLED, false),
                dailyReminderHour = prefs.getInt(KEY_DAILY_REMINDER_HOUR, 20).coerceIn(0, 23),
                dailyReminderMinute = prefs.getInt(KEY_DAILY_REMINDER_MINUTE, 0).coerceIn(0, 59),
            ),
        )
    }
    return remember(state, prefs) {
        ValryPreferencesController(
            preferences = state,
            onToggleDynamicColor = { next ->
                state = state.copy(dynamicColorEnabled = next)
                prefs.edit { putBoolean(KEY_DYNAMIC_COLOR, next) }
            },
            onSelectThemeMode = { next ->
                state = state.copy(themeMode = next)
                prefs.edit { putString(KEY_THEME_MODE, next.name) }
            },
            onSelectAccentSeed = { next ->
                state = state.copy(accentSeed = next)
                prefs.edit { putString(KEY_ACCENT_SEED, next.key) }
            },
            onUpdateDisplayName = { next ->
                val sanitized = next.trim().take(40)
                state = state.copy(displayName = sanitized)
                prefs.edit { putString(KEY_DISPLAY_NAME, sanitized) }
            },
            onUpdateAccountIdentity = { email, photoUrl, googleNickname, resolvedDisplayName ->
                val sanitizedName = resolvedDisplayName.trim().take(40)
                val sanitizedNick = googleNickname.trim().take(40)
                val cleanEmail = email.trim()
                val cleanPhoto = photoUrl.trim()
                state = state.copy(
                    accountEmail = cleanEmail,
                    photoUrl = cleanPhoto,
                    googleDefaultNickname = sanitizedNick,
                    displayName = sanitizedName,
                )
                prefs.edit {
                    putString(KEY_ACCOUNT_EMAIL, cleanEmail)
                    putString(KEY_PHOTO_URL, cleanPhoto)
                    putString(KEY_GOOGLE_NICKNAME, sanitizedNick)
                    putString(KEY_DISPLAY_NAME, sanitizedName)
                }
            },
            onClearAccountIdentity = {
                state = state.copy(
                    accountEmail = "",
                    photoUrl = "",
                    googleDefaultNickname = "",
                    displayName = "",
                )
                prefs.edit {
                    remove(KEY_ACCOUNT_EMAIL)
                    remove(KEY_PHOTO_URL)
                    remove(KEY_GOOGLE_NICKNAME)
                    remove(KEY_DISPLAY_NAME)
                }
            },
            onToggleHideWalletBalance = { next ->
                state = state.copy(hideWalletBalance = next)
                prefs.edit { putBoolean(KEY_HIDE_WALLET_BALANCE, next) }
                com.valry.app.core.widget.ValryWidgetUpdater.requestUpdate(context)
            },
            onToggleAutoHideOnLaunch = { next ->
                state = state.copy(autoHideOnLaunch = next)
                prefs.edit { putBoolean(KEY_AUTO_HIDE_ON_LAUNCH, next) }
            },
            onUpdateGlassIntensity = { next ->
                val clamped = next.coerceIn(0f, 1f)
                state = state.copy(glassIntensity = clamped)
                prefs.edit { putFloat(KEY_GLASS_INTENSITY, clamped) }
            },
            onSelectLanguage = { next ->
                state = state.copy(language = next)
                prefs.edit { putString(KEY_APP_LANGUAGE, next.code) }
                com.valry.app.core.widget.ValryWidgetUpdater.requestUpdate(context)
            },
            onUpdateDailyReminder = { enabled, hour, minute ->
                val clampedHour = hour.coerceIn(0, 23)
                val clampedMinute = minute.coerceIn(0, 59)
                state = state.copy(
                    dailyReminderEnabled = enabled,
                    dailyReminderHour = clampedHour,
                    dailyReminderMinute = clampedMinute,
                )
                prefs.edit {
                    putBoolean(KEY_DAILY_REMINDER_ENABLED, enabled)
                    putInt(KEY_DAILY_REMINDER_HOUR, clampedHour)
                    putInt(KEY_DAILY_REMINDER_MINUTE, clampedMinute)
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ValryTheme(
    themeMode: ValryThemeMode = ValryThemeMode.SYSTEM,
    accentSeed: ValryAccentSeed = ValryAccentSeed.INDIGO,
    dynamicColor: Boolean = false,
    language: ValryLanguage = ValryLanguage.INDONESIAN,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ValryThemeMode.SYSTEM -> systemDark
        ValryThemeMode.LIGHT -> false
        ValryThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val baseConfig = LocalConfiguration.current
    val themedConfiguration = remember(baseConfig, darkTheme) {
        Configuration(baseConfig).apply {
            val nightMask = if (darkTheme) {
                Configuration.UI_MODE_NIGHT_YES
            } else {
                Configuration.UI_MODE_NIGHT_NO
            }
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or nightMask
        }
    }
    val rawColorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> valryColorSchemeFor(accentSeed = accentSeed, isDark = darkTheme)
    }
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val animatedColorScheme = if (animationsEnabled) {
        animateColorScheme(rawColorScheme)
    } else {
        rawColorScheme
    }

    val extendedColors = remember(animatedColorScheme, darkTheme) {
        valryExtendedColorsFor(animatedColorScheme, isDark = darkTheme)
    }
    val numericTypography = ValryNumericTypography()

    CompositionLocalProvider(
        LocalConfiguration provides themedConfiguration,
        LocalValryColors provides extendedColors,
        LocalValryNumericTypography provides numericTypography,
        LocalValryLanguage provides language,
    ) {
        MaterialExpressiveTheme(
            colorScheme = animatedColorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = ValryShapes,
            typography = ValryTypography,
            content = content,
        )
    }
}

@Composable
private fun animateSchemeColor(target: Color): Color {
    val color by animateColorAsState(
        targetValue = target,
        animationSpec = MotionSpecs.gentleSpring(),
        label = "theme_color_transition",
    )
    return color
}

@Composable
private fun animateColorScheme(target: ColorScheme): ColorScheme {
    return target.copy(
        primary = animateSchemeColor(target.primary),
        onPrimary = animateSchemeColor(target.onPrimary),
        primaryContainer = animateSchemeColor(target.primaryContainer),
        onPrimaryContainer = animateSchemeColor(target.onPrimaryContainer),
        inversePrimary = animateSchemeColor(target.inversePrimary),
        secondary = animateSchemeColor(target.secondary),
        onSecondary = animateSchemeColor(target.onSecondary),
        secondaryContainer = animateSchemeColor(target.secondaryContainer),
        onSecondaryContainer = animateSchemeColor(target.onSecondaryContainer),
        tertiary = animateSchemeColor(target.tertiary),
        onTertiary = animateSchemeColor(target.onTertiary),
        tertiaryContainer = animateSchemeColor(target.tertiaryContainer),
        onTertiaryContainer = animateSchemeColor(target.onTertiaryContainer),
        background = animateSchemeColor(target.background),
        onBackground = animateSchemeColor(target.onBackground),
        surface = animateSchemeColor(target.surface),
        onSurface = animateSchemeColor(target.onSurface),
        surfaceVariant = animateSchemeColor(target.surfaceVariant),
        onSurfaceVariant = animateSchemeColor(target.onSurfaceVariant),
        surfaceContainerLowest = animateSchemeColor(target.surfaceContainerLowest),
        surfaceContainerLow = animateSchemeColor(target.surfaceContainerLow),
        surfaceContainer = animateSchemeColor(target.surfaceContainer),
        surfaceContainerHigh = animateSchemeColor(target.surfaceContainerHigh),
        surfaceContainerHighest = animateSchemeColor(target.surfaceContainerHighest),
        inverseSurface = animateSchemeColor(target.inverseSurface),
        inverseOnSurface = animateSchemeColor(target.inverseOnSurface),
        outline = animateSchemeColor(target.outline),
        outlineVariant = animateSchemeColor(target.outlineVariant),
        error = animateSchemeColor(target.error),
        onError = animateSchemeColor(target.onError),
        errorContainer = animateSchemeColor(target.errorContainer),
        onErrorContainer = animateSchemeColor(target.onErrorContainer),
    )
}

object ValryThemeTokens {
    val colors: ValryExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalValryColors.current

    val numeric: ValryNumericTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalValryNumericTypography.current

    val language: ValryLanguage
        @Composable
        @ReadOnlyComposable
        get() = LocalValryLanguage.current
}
