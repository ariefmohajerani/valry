package com.valry.app.ui.settings

import android.animation.ValueAnimator
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberSliderState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.valry.app.BuildConfig
import com.valry.app.core.designsystem.component.ExpressiveSegmentedControl
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryPreferencesController
import com.valry.app.core.designsystem.theme.ValryThemeMode
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.groupedItemShape
import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.i18n.localizedLabel
import com.valry.app.core.i18n.pick
import com.valry.app.core.i18n.tr
import com.valry.app.core.reminder.DailyReminderScheduler
import com.valry.app.core.util.ApkInstallHelper
import com.valry.app.core.util.PlayStoreHelper
import com.valry.app.domain.update.AppReleaseInfo
import com.valry.app.domain.update.AppVersionHelper
import com.valry.app.ui.navigation.LiquidGlassDockPreviewCard
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ThemeSettingsSheet(
    preferencesController: ValryPreferencesController,
    onShowMessage: (String) -> Unit,
    onClose: () -> Unit,
) {
    val prefs = preferencesController.preferences
    val lang = ValryThemeTokens.language
    val systemDark = isSystemInDarkTheme()
    val isDark = when (prefs.themeMode) {
        ValryThemeMode.SYSTEM -> systemDark
        ValryThemeMode.LIGHT -> false
        ValryThemeMode.DARK -> true
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = tr("Tema & Warna", "Theme & Colors"),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Brightness6,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = tr("Mode Aplikasi", "App Theme"),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            ExpressiveSegmentedControl(
                items = ValryThemeMode.entries,
                selectedItem = prefs.themeMode,
                onItemSelected = preferencesController.onSelectThemeMode,
                label = { it.localizedLabel(lang) },
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dynamic Color",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = tr(
                                "Ambil warna dari wallpaper (Android 12+)",
                                "Match colors from wallpaper (Android 12+)",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = prefs.dynamicColorEnabled,
                        onCheckedChange = { next ->
                            preferencesController.onToggleDynamicColor(next)
                            onShowMessage(
                                if (next) {
                                    lang.pick("Dynamic Color diaktifkan", "Dynamic Color enabled")
                                } else {
                                    lang.pick(
                                        "Menggunakan palet ${prefs.accentSeed.label}",
                                        "Using ${prefs.accentSeed.label} palette",
                                    )
                                },
                            )
                        },
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.ColorLens,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = tr("Accent Color", "Accent Color"),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (prefs.dynamicColorEnabled) {
                            tr("Ketuk warna untuk memakai palet Valry", "Tap a color to apply Valry palette")
                        } else {
                            tr("Aktif: ${prefs.accentSeed.label}", "Active: ${prefs.accentSeed.label}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            AccentSeedPickerRow(
                selectedSeed = prefs.accentSeed,
                dynamicColorActive = prefs.dynamicColorEnabled,
                isDark = isDark,
                onSelectSeed = { seed ->
                    if (prefs.dynamicColorEnabled) {
                        preferencesController.onToggleDynamicColor(false)
                    }
                    preferencesController.onSelectAccentSeed(seed)
                    onShowMessage(
                        lang.pick("Palet ${seed.label} diterapkan", "${seed.label} palette applied"),
                    )
                },
            )
        }

        Button(
            onClick = onClose,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(20.dp),
        ) {
            Text(tr("Selesai", "Done"), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiquidGlassSettingsSheet(
    glassIntensity: Float,
    onUpdateGlassIntensity: (Float) -> Unit,
    onClose: () -> Unit,
) {
    val lang = ValryThemeTokens.language
    val glassPercent = (glassIntensity * 100f).roundToInt().coerceIn(0, 100)
    val glassModeLabel = when {
        glassIntensity < 0.35f -> tr("Frosted halus · Blur pekat", "Soft Frosted · Dense blur")
        glassIntensity <= 0.70f -> tr("Seimbang · Refraksi lembut", "Balanced · Soft refraction")
        else -> tr("Crystal Liquid · Refraksi & kilau tajam", "Crystal Liquid · Crisp refraction & shine")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.WaterDrop,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("Efek Liquid Glass", "Liquid Glass Effect"),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = glassModeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "$glassPercent%",
                style = ValryThemeTokens.numeric.titleMetric,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        LiquidGlassDockPreviewCard(glassIntensity = glassIntensity)

        val sliderState = rememberSliderState(
            value = glassIntensity,
        )
        LaunchedEffect(glassIntensity) {
            if (abs(sliderState.value - glassIntensity) > 0.005f) {
                sliderState.value = glassIntensity
            }
        }
        Slider(
            state = sliderState,
            onValueChange = { next ->
                sliderState.value = next
                onUpdateGlassIntensity(next)
            },
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = lang.pick(
                        "Intensitas efek Liquid Glass $glassPercent persen",
                        "Liquid Glass intensity $glassPercent percent",
                    )
                },
        )

        val presets = listOf(
            "Frosted" to 0.22f,
            tr("Seimbang", "Balanced") to 0.52f,
            "Crystal" to 0.84f,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            presets.forEach { (presetLabel, presetValue) ->
                val isActive = glassIntensity in (presetValue - 0.06f)..(presetValue + 0.06f)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isActive) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    border = if (isActive) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                    } else {
                        null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .tactilePress(
                            withHaptic = true,
                            onClick = { onUpdateGlassIntensity(presetValue) },
                        )
                        .semantics {
                            role = Role.RadioButton
                            selected = isActive
                            contentDescription = "Preset Liquid Glass $presetLabel"
                        },
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = presetLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (isActive) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
        }

        Text(
            text = tr(
                "Mengatur pembiasan optik dan transparansi dock navigasi serta tombol aksi mengambang.",
                "Controls optical refraction and translucency on the navigation dock and floating action buttons.",
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Button(
            onClick = onClose,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(20.dp),
        ) {
            Text(tr("Selesai", "Done"), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun LanguageSettingsSheet(
    currentLanguage: ValryLanguage,
    onSelectLanguage: (ValryLanguage) -> Unit,
    onClose: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = tr("Pilih Bahasa", "Choose Language"),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = tr(
                "Semua tab, tanggal, kategori bawaan, dan dialog langsung mengikuti pilihan ini.",
                "All tabs, dates, default categories, and sheets switch immediately.",
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        val entries = ValryLanguage.entries
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            entries.forEachIndexed { index, languageOption ->
                val isSelected = languageOption == currentLanguage
                val shape = groupedItemShape(index, entries.size, outerRadius = 22.dp, innerRadius = 6.dp)
                val subtitle = when (languageOption) {
                    ValryLanguage.INDONESIAN -> tr(
                        "Tampilkan seluruh aplikasi dalam Bahasa Indonesia",
                        "Display the entire app in Indonesian",
                    )
                    ValryLanguage.ENGLISH -> tr(
                        "Tampilkan seluruh aplikasi dalam Bahasa Inggris",
                        "Display the entire app in English",
                    )
                }

                Surface(
                    shape = shape,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    border = if (isSelected) {
                        BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                    } else {
                        null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .tactilePress(withHaptic = true, onClick = { onSelectLanguage(languageOption) })
                        .semantics {
                            role = Role.RadioButton
                            selected = isSelected
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = languageOption.nativeLabel,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = onClose,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(20.dp),
        ) {
            Text(tr("Selesai", "Done"), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun ProfileEditorSheet(
    currentDisplayName: String,
    googleDefaultNickname: String,
    email: String,
    photoUrl: String,
    onSaveDisplayName: (String) -> Unit,
) {
    var name by remember(currentDisplayName) { mutableStateOf(currentDisplayName) }
    val showGmailNickReset = googleDefaultNickname.isNotBlank() &&
        !name.trim().equals(googleDefaultNickname, ignoreCase = true)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            com.valry.app.core.designsystem.component.UserProfileAvatar(
                photoUrl = photoUrl,
                displayName = name.ifBlank { currentDisplayName },
                size = 56.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("Profil Akun", "Account Profile"),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (email.isNotBlank()) {
                    Text(
                        text = email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Text(
            text = if (email.isBlank()) {
                tr(
                    "Nama panggilan ini dipakai untuk sapaan Beranda dan Tab Me di perangkat ini. Setelah menghubungkan akun Google, foto profil Gmail akan ikut disinkronkan.",
                    "This display name is used for your Home greeting and Tab Me on this phone. Your Gmail profile photo syncs automatically once you connect Google.",
                )
            } else {
                tr(
                    "Nama tampilan dipakai untuk sapaan di Beranda dan profil Tab Me. Foto diambil otomatis dari akun Google kamu.",
                    "Display name is used for your Home greeting and Tab Me profile. Your photo updates automatically from your Google account.",
                )
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = name,
            onValueChange = { if (it.length <= 40) name = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(tr("Nama panggilan", "Display name")) },
            placeholder = {
                Text(
                    googleDefaultNickname.ifBlank {
                        tr("Masukkan nama panggilanmu", "Enter your nickname")
                    },
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        )

        if (showGmailNickReset) {
            OutlinedButton(
                onClick = { name = googleDefaultNickname },
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(
                    text = tr(
                        "Gunakan nama panggilan Gmail ($googleDefaultNickname)",
                        "Use Gmail nickname ($googleDefaultNickname)",
                    ),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }

        Button(
            onClick = { onSaveDisplayName(name.trim()) },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Text(tr("Simpan Profil", "Save Profile"), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyReminderSheet(
    enabled: Boolean,
    hour: Int,
    minute: Int = 0,
    onSaveReminder: (enabled: Boolean, hour: Int, minute: Int) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val lang = ValryThemeTokens.language
    var draftEnabled by remember(enabled) { mutableStateOf(enabled) }
    var draftHour by remember(hour) { mutableIntStateOf(hour.coerceIn(0, 23)) }
    var draftMinute by remember(minute) { mutableIntStateOf(minute.coerceIn(0, 59)) }
    var showCustomTimeDialog by remember { mutableStateOf(false) }
    var useKeyboardTimeInput by remember { mutableStateOf(false) }
    var canExactAlarm by remember {
        mutableStateOf(DailyReminderScheduler.canScheduleExactAlarms(context))
    }
    var testStatusMessage by remember { mutableStateOf<String?>(null) }
    val deviceTimeZoneLabel = remember { DailyReminderScheduler.formatDeviceTimeZoneLabel() }

    DisposableEffect(lifecycleOwner, draftEnabled, draftHour, draftMinute) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val allowed = DailyReminderScheduler.canScheduleExactAlarms(context)
                val justGranted = !canExactAlarm && allowed
                canExactAlarm = allowed
                if (justGranted && draftEnabled) {
                    DailyReminderScheduler.scheduleOrCancel(context, true, draftHour, draftMinute)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        draftEnabled = granted
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = tr("Pengingat Catat Harian", "Daily Ledger Reminder"),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = tr(
                "Terima notifikasi harian sekali sehari agar pengeluaran harian tidak terlewat dicatat.",
                "Get a gentle once-a-day notification so daily expenses never slip past.",
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = tr("Aktifkan Pengingat Harian", "Enable Daily Reminder"),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Switch(
                    checked = draftEnabled,
                    onCheckedChange = { wantEnable ->
                        if (wantEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                                context,
                                android.Manifest.permission.POST_NOTIFICATIONS,
                            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                draftEnabled = true
                            } else {
                                notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            }
                        } else {
                            draftEnabled = wantEnable
                        }
                    },
                )
            }
        }

        if (draftEnabled) {
            val formattedTime = "%02d:%02d".format(draftHour, draftMinute)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .tactilePress(withHaptic = true) { showCustomTimeDialog = true }
                    .semantics { role = Role.Button },
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Jam pengingat aktif", "Active reminder time"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = formattedTime,
                            style = ValryThemeTokens.numeric.headlineMetric,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = tr("Ketuk untuk pilih jam & menit bebas", "Tap to pick any custom hour & minute"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tr(
                                "Zona waktu HP: $deviceTimeZoneLabel (otomatis)",
                                "Device time zone: $deviceTimeZoneLabel (auto)",
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = tr("Ubah Jam", "Pick Time"),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }

            Text(
                text = tr("Template cepat", "Quick presets"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            val quickPresets = listOf(
                Triple(8, 0, tr("Pagi", "Morning")),
                Triple(13, 0, tr("Siang", "Midday")),
                Triple(20, 30, tr("Malam", "Evening")),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                quickPresets.forEach { (presetHour, presetMinute, periodLabel) ->
                    val isSelected = draftHour == presetHour && draftMinute == presetMinute
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .tactilePress(withHaptic = true) {
                                draftHour = presetHour
                                draftMinute = presetMinute
                            }
                            .semantics {
                                role = Role.RadioButton
                                selected = isSelected
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        border = if (isSelected) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                        } else {
                            null
                        },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = "%02d:%02d".format(presetHour, presetMinute),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                ),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                            Text(
                                text = periodLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
            }

            if (!canExactAlarm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = tr(
                                "Izin Alarm Tepat Waktu Belum Aktif",
                                "Exact Alarm Permission Not Enabled",
                            ),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = tr(
                                "Tanpa izin ini, Android bisa menunda pengingat beberapa menit saat mode hemat daya. Aktifkan agar notifikasi muncul tepat waktu.",
                                "Without this permission, Android may delay reminders by a few minutes in Doze mode. Enable it for on-time delivery.",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        FilledTonalButton(
                            onClick = {
                                val opened = DailyReminderScheduler.openExactAlarmSettings(context)
                                if (!opened) {
                                    testStatusMessage = lang.pick(
                                        "Buka Pengaturan > Aplikasi > Valry > Alarm & Pengingat",
                                        "Open Settings > Apps > Valry > Alarms & Reminders",
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Text(
                                text = tr("Izinkan Alarm Tepat Waktu", "Allow Exact Alarm"),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    val posted = DailyReminderScheduler.showReminderNotification(context)
                    testStatusMessage = if (posted) {
                        lang.pick(
                            "Notifikasi tes dikirim. Cek bar notifikasi HP kamu.",
                            "Test notification sent. Check your notification shade.",
                        )
                    } else {
                        lang.pick(
                            "Izin notifikasi belum aktif. Aktifkan di Pengaturan HP.",
                            "Notification permission is off. Enable it in system settings.",
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 46.dp),
                shape = RoundedCornerShape(18.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = tr("Kirim Notifikasi Tes", "Send Test Notification"),
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            testStatusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onClose,
                modifier = Modifier.weight(1f).height(50.dp),
                shape = RoundedCornerShape(20.dp),
            ) {
                Text(tr("Batal", "Cancel"))
            }
            Button(
                onClick = {
                    onSaveReminder(draftEnabled, draftHour, draftMinute)
                    onClose()
                },
                modifier = Modifier.weight(1.3f).height(50.dp),
                shape = RoundedCornerShape(20.dp),
            ) {
                Text(tr("Simpan Jadwal", "Save Schedule"))
            }
        }
    }

    if (showCustomTimeDialog) {
        val timePickerState = rememberTimePickerState(
            initialHour = draftHour,
            initialMinute = draftMinute,
            is24Hour = true,
        )

        AlertDialog(
            onDismissRequest = { showCustomTimeDialog = false },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = tr("Atur Jam Pengingat", "Set Reminder Time"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                    IconButton(
                        onClick = { useKeyboardTimeInput = !useKeyboardTimeInput },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = if (useKeyboardTimeInput) Icons.Rounded.Schedule else Icons.Rounded.Keyboard,
                            contentDescription = if (useKeyboardTimeInput) {
                                tr("Gunakan jam putar", "Use dial picker")
                            } else {
                                tr("Ketik jam dengan keyboard", "Type time with keyboard")
                            },
                        )
                    }
                }
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (useKeyboardTimeInput) {
                        TimeInput(state = timePickerState)
                    } else {
                        TimePicker(state = timePickerState)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        draftHour = timePickerState.hour
                        draftMinute = timePickerState.minute
                        showCustomTimeDialog = false
                    },
                ) {
                    Text(tr("Terapkan", "Apply"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomTimeDialog = false }) {
                    Text(tr("Batal", "Cancel"))
                }
            },
        )
    }
}

@Composable
fun SignOutConfirmSheet(
    email: String,
    pendingSyncCount: Int,
    onConfirmSignOut: () -> Unit,
    onCancel: () -> Unit,
) {
    val valryColors = ValryThemeTokens.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = tr("Keluar dari Akun?", "Sign Out of Valry?"),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = tr(
                "Data yang sudah tersinkron tetap tersimpan aman di Firebase akun $email dan cache lokal di HP ini akan dibersihkan.",
                "Synced records stay safely backed up in Firebase under $email, and local cached records on this phone will be cleared.",
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (pendingSyncCount > 0) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = valryColors.negativeContainer,
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = valryColors.negative,
                    )
                    Text(
                        text = tr(
                            "Perhatian: Masih ada $pendingSyncCount perubahan offline yang belum diunggah ke Cloud. Sebaiknya hubungkan internet dan Sinkronkan dulu sebelum keluar.",
                            "Warning: $pendingSyncCount offline changes have not finished uploading yet. Sync while online first before signing out.",
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = valryColors.negative,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f).height(52.dp),
                shape = RoundedCornerShape(20.dp),
            ) {
                Text(tr("Batal", "Cancel"))
            }
            Button(
                onClick = onConfirmSignOut,
                modifier = Modifier.weight(1f).height(52.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                Text(tr("Keluar", "Sign Out"))
            }
        }
    }
}

@Composable
fun ClearTransactionsConfirmSheet(
    transactionCount: Int,
    accountEmail: String,
    isSignedInToCloud: Boolean,
    isClearing: Boolean,
    onConfirmClear: () -> Unit,
    onCancel: () -> Unit,
) {
    val valryColors = ValryThemeTokens.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = tr("Hapus Data Transaksi?", "Clear Transaction Data?"),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )

        if (transactionCount <= 0 && !isClearing) {
            Text(
                text = tr(
                    "Belum ada catatan transaksi yang tersimpan. Dompet, kategori, anggaran, dan tujuan tabunganmu tetap aman.",
                    "There are no transaction entries saved right now. Your wallets, categories, budgets, and saving goals remain untouched.",
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(20.dp),
            ) {
                Text(tr("Tutup", "Close"))
            }
        } else {
            Text(
                text = if (isSignedInToCloud && accountEmail.isNotBlank()) {
                    tr(
                        "Tindakan ini akan menghapus seluruh $transactionCount catatan pemasukan dan pengeluaran dari perangkat ini serta dari Cloud Firestore ($accountEmail).",
                        "This will delete all $transactionCount income and expense entries from this phone and from Cloud Firestore ($accountEmail).",
                    )
                } else {
                    tr(
                        "Tindakan ini akan menghapus seluruh $transactionCount catatan pemasukan dan pengeluaran di perangkat ini.",
                        "This will delete all $transactionCount income and expense entries on this phone.",
                    )
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Text(
                    text = tr(
                        "Dompet beserta saldo awal, kategori kustom, anggaran, tujuan tabungan, serta pengaturan tampilan tidak akan dihapus.",
                        "Wallets and opening balances, custom categories, budgets, saving goals, and display preferences will stay intact.",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp),
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = valryColors.negativeContainer,
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = valryColors.negative,
                    )
                    Text(
                        text = tr(
                            "Data transaksi yang dihapus tidak dapat dikembalikan. Gunakan Ekspor Transaksi ke CSV lebih dulu jika ingin menyimpan cadangan.",
                            "Deleted transactions cannot be restored. Use Export Transactions to CSV first if you want a backup copy.",
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = valryColors.negative,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    enabled = !isClearing,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Text(tr("Batal", "Cancel"))
                }
                Button(
                    onClick = onConfirmClear,
                    enabled = !isClearing && transactionCount > 0,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    if (isClearing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onError,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("Menghapus...", "Clearing..."))
                    } else {
                        Text(tr("Hapus Semua", "Clear All"))
                    }
                }
            }
        }
    }
}

private data class ReleaseLogEntry(
    val version: String,
    val title: String,
    val notes: List<String>,
)

private val releaseHistory = listOf(
    ReleaseLogEntry(
        version = "v1.9.17",
        title = "Widget Responsif, Tagihan Berulang & Split Bill",
        notes = listOf(
            "Widget layar beranda kini bisa diubah ukurannya secara fleksibel ke 5 tata letak adaptif (2x1, 4x1, 2x2, 4x2, hingga 4x3 dengan daftar 3 dompet utama).",
            "Menambahkan siklus Tagihan Berulang (Mingguan, Bulanan, Tahunan) yang otomatis membuat jadwal periode berikutnya saat lunas, lengkap dengan pengingat jatuh tempo lokal jam 09:00 (Hari-H, H-1, H-3).",
            "Menghadirkan kalkulator Patungan / Split Bill (Bagi Rata atau Per Orang, pajak, service, diskon, salin ringkasan WhatsApp, dan Catat Porsiku) serta menyelaraskan sheet Transfer dan Perencanaan dengan tombol Liquid Glass Haze 2.2.0.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.9.16",
        title = "Tumpukan Kartu Dompet, Preview Live & Fan Deck",
        notes = listOf(
            "Merombak Tab Dompet menjadi tumpukan kartu vertikal berwarna sesuai identitas tiap dompet dengan ekspansi langsung di tempat yang mulus, tombol Tutup bertahap, serta animasi geser urutan yang tetap menghormati pengaturan animasi sistem.",
            "Menambahkan kartu preview dompet secara live di Tambah dan Edit Dompet dengan input Saldo Awal tetap terpusat di tengah serta tampilan grid 2 kolom untuk warna Bank dan E-Wallet agar label tidak terpotong.",
            "Menghadirkan pemilih dompet model tumpukan kipas horizontal di Tambah dan Edit Transaksi dengan satu angka saldo saat ini, penanda Saldo kurang saat pengeluaran melebihi saldo, serta tombol Simpan bergaya Liquid Glass Haze 2.2.0.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.9.15",
        title = "Enkripsi Backup JSON (AES-256) & Kunci Pemulihan",
        notes = listOf(
            "Menambahkan opsi Enkripsi Backup AES-256-GCM untuk backup JSON manual maupun Auto-Backup terjadwal menggunakan Kunci Pemulihan 24 karakter yang dibuat otomatis oleh aplikasi.",
            "Dilengkapi tombol Salin Kunci 1 ketuk, penyimpanan kunci lokal terenkripsi lewat Android Keystore untuk Auto-Backup, verifikasi biometrik saat menampilkan kunci jika Kunci Aplikasi aktif, serta opsi Buat Kunci Baru.",
            "Saat memulihkan berkas backup terenkripsi, tersedia prompt Kunci Pemulihan dengan tombol Tempel dari Clipboard, sementara berkas backup JSON lama tetap kompatibel sepenuhnya.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.9.14",
        title = "Preview Widget Material You & Judul Widget di Launcher",
        notes = listOf(
            "Menambahkan live preview widget Material You (previewLayout) untuk Android 12+ lengkap dengan angka contoh realistis yang otomatis mengikuti tema terang, gelap, dan warna wallpaper.",
            "Menyertakan gambar preview statis beresolusi tinggi (previewImage) sebagai cadangan untuk Android 11 ke bawah atau launcher yang menampilkan preview gambar.",
            "Memperbarui judul widget di pemilih launcher menjadi Ringkasan Saldo / Balance Summary agar lebih informatif.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.9.13",
        title = "Onboarding Interaktif 4 Langkah untuk Mode Tamu Baru",
        notes = listOf(
            "Menghadirkan layar pengenalan interaktif 4 langkah (nama panggilan & bahasa, live preview Tema + Liquid Glass Dock, saldo awal dompet & privasi, serta target anggaran bulanan) saat pertama kali masuk Mode Tamu setelah instalasi baru.",
            "Menampilkan informasi penyimpanan lokal yang sesuai untuk Mode Tamu, meneruskan nama panggilan dari sheet intro secara otomatis, dan melanjutkan langkah jika aplikasi sempat tertutup di tengah proses.",
            "Pengguna Mode Tamu lama tetap langsung masuk ke Beranda tanpa terganggu, dan pengguna tamu yang sudah selesai onboarding tidak akan diminta mengulang lagi saat nanti menghubungkan akun Google.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.9.12",
        title = "Kategori & Ikon Transfer Khusus serta Arus Kas Bersih dari Transfer Internal",
        notes = listOf(
            "Menambahkan kategori bawaan Transfer Keluar dan Transfer Masuk beserta 3 ikon transfer baru (transfer_out, transfer_in, transfer) yang juga bisa dipakai untuk kategori custom, lengkap dengan migrasi otomatis 1x untuk riwayat transfer lama.",
            "Mengecualikan transfer antar dompet dari total Pengeluaran/Pemasukan Beranda, Grafik Analitik, Rem Harian, Smart Insights/AI, Budget bulanan, dan ringkasan Hari Ini di Widget agar laporan arus kas lebih akurat, sementara saldo tiap dompet tetap terhitung tepat.",
            "Memisahkan biaya admin transfer sebagai transaksi pengeluaran tersendiri serta menyempurnakan deteksi top-up ShopeePay agar tidak salah masuk ke kategori Belanja.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.9.11",
        title = "Biaya Admin Transfer Otomatis, Fleksibel, dan Tersimpan per Pasangan Dompet",
        notes = listOf(
            "Menambahkan field Biaya Admin di Transfer Antar Dompet dengan chip cepat (Gratis, Rp 500, Rp 1.000, Rp 2.500, Rp 6.500), input manual bebas, serta deteksi tarif otomatis antar bank dan e-wallet Indonesia.",
            "Mendukung dua mode biaya admin (Di luar nominal atau Potong nominal) yang otomatis menyesuaikan kebiasaan aplikasi (misalnya potong nominal untuk top-up ShopeePay) dan bisa diubah dalam 1 ketukan lengkap dengan ringkasan saldo keluar/masuk secara langsung.",
            "Mengingat tarif dan mode biaya admin terakhir untuk setiap pasangan dompet jika diedit manual, serta otomatis terisi saat menggabungkan pasangan transfer dari notifikasi.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.9.10",
        title = "Perbaikan Deteksi myBCA & ShopeePay, Gabung Top-Up dengan Biaya Admin, dan Ikon Aplikasi Ekspresif",
        notes = listOf(
            "Memperbaiki deteksi notifikasi myBCA bahasa Inggris (You spent / You Received) dan pembayaran ShopeePay dengan nominal di tengah kalimat, sekaligus merapikan nama merchant generik menjadi Top Up atau Transfer Masuk.",
            "Deteksi pasangan Transfer/Top-Up kini tetap mengenali selisih biaya admin (hingga Rp 6.500, misalnya keluar BCA Rp 35.000 dan masuk ShopeePay Rp 34.500 admin Rp 500) agar saldo kedua dompet akurat.",
            "Daftar aplikasi di Catat dari Notifikasi kini memakai 8 shape khas MD3 Expressive dan warna brand masing-masing bank/e-wallet.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.9.9",
        title = "Kunci Aplikasi Biometrik & PIN, Widget Beranda, Shape Dompet MD3 Expressive, dan Auto-Capture Lebih Cerdas",
        notes = listOf(
            "Kunci Aplikasi opsional dengan 6 digit PIN + biometrik (sidik jari/wajah), animasi tombol & shape angka acak khas MD3 Expressive, opsi jeda kunci otomatis (Langsung / 1 menit / 5 menit), dan perlindungan layar FLAG_SECURE.",
            "Widget Beranda Material You (4x2) untuk melihat total saldo, pemasukan/pengeluaran bulan ini, tombol sembunyikan saldo, serta akses cepat + Pengeluaran dan + Pemasukan.",
            "Bentuk ikon dompet kini tampil variatif mengikuti 8 shape khas Material 3 Expressive secara konsisten di seluruh layar dompet, pemilih transaksi, filter, dan onboarding.",
            "Auto-Capture Notifikasi lebih pintar: menampilkan jam transaksi di kartu draft & daftar transaksi, auto-belajar kategori berdasarkan catatan & koreksi pengguna 100% di perangkat, serta pencegahan duplikat lintas perangkat.",
            "Pintasan cepat ikon aplikasi (App Shortcuts) saat menahan ikon Valry di layar utama untuk langsung mencatat + Pengeluaran atau + Pemasukan.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.9.8",
        title = "Warna Bank & E-Wallet Indonesia + Perbaikan Pengingat Harian",
        notes = listOf(
            "Menambahkan 12 warna khas bank & e-wallet Indonesia (GoPay, DANA, OVO, ShopeePay, BCA, Mandiri, BRI, BNI, BSI, Jago, SeaBank, blu) khusus di pemilih warna dompet, terbagi rapi menjadi Bank & E-Wallet dan Warna Umum.",
            "Memperbaiki Pengingat Harian agar lebih tepat waktu dan tahan mode hemat daya menggunakan alarm presisi (SCHEDULE_EXACT_ALARM dengan fallback aman), mengikuti zona waktu HP otomatis (WIB/WITA/WIT/lainnya), serta otomatis dijadwalkan ulang saat ganti zona waktu, ubah jam, atau update aplikasi.",
            "Menampilkan label zona waktu perangkat di Pengingat Harian lengkap dengan pintasan Izinkan Alarm Tepat Waktu (Android 12+) dan tombol Kirim Notifikasi Tes.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.9.7",
        title = "Catat Otomatis dari Notifikasi (Beta) & Tab Me Lebih Ringkas",
        notes = listOf(
            "Menambahkan fitur opsional Catat dari Notifikasi di Tab Me > Manajemen Data (mati secara default, 100% lokal di HP) dengan daftar putih 12 bank & e-wallet Indonesia, pengungkapan privasi jelas, dan tombol simulasi untuk tester.",
            "Menghadirkan parser anti-OTP/promo/gagal, deduplikasi otomatis, deteksi pasangan Transfer (misal BCA ke GoPay), antrean Draft Terdeteksi di Beranda & Transaksi, serta notifikasi 1-tap [Simpan], [Edit], [Abaikan], atau [Gabung Transfer].",
            "Merapikan Tab Me dengan menyatukan Tema & Liquid Glass, Backup & Ekspor Data (JSON, Auto-Backup, dan CSV), Pembaruan & Catatan Rilis, serta Ketentuan & Privasi ke dalam modal sheet bertab.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.9.6",
        title = "Backup & Pulihkan JSON Lengkap + Auto-Backup Rolling 2 File",
        notes = listOf(
            "Menambahkan menu Backup & Pulihkan JSON di Tab Me > Manajemen data (berlaku untuk Mode Tamu maupun akun Google) guna mengekspor dan memulihkan seluruh 6 tabel data Valry lewat pemilih berkas Android tanpa izin penyimpanan tambahan.",
            "Menghadirkan pratinjau isi berkas backup, validasi struktur & relasi data, serta pilihan pemulihan Gabungkan (aman, deduplikasi otomatis) atau Ganti Semua Data secara atomik.",
            "Menambahkan Auto-Backup Lokal terjadwal (default mati) dengan pilihan Harian atau Mingguan ke folder pilihanmu, menyimpan maksimal 2 file terbaru (valry-backup-latest.json dan valry-backup-prev.json) agar hemat ruang dan aman dari penulisan terputus.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.9.5",
        title = "Pembaruan Google Play & Notifikasi Versi Baru di Tab Me",
        notes = listOf(
            "Mengaktifkan kembali menu Periksa Pembaruan di Tab Me pada build Google Play untuk mengecek versi terbaru beserta catatan perubahan secara langsung, lalu mengarahkan ke halaman Valry di Play Store tanpa unduhan APK luar.",
            "Menambahkan notifikasi sistem Android saat versi baru terdeteksi lengkap dengan cuplikan catatan perubahan serta badge Baru di baris Periksa Pembaruan.",
            "Menambahkan tombol Buka di Google Play pada build GitHub disertai pengingat migrasi aman (login Google atau ekspor CSV lalu uninstall APK GitHub karena kunci tanda tangan berbeda).",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.9.4",
        title = "Ringkasan Bersih Harian di Tab Transaksi",
        notes = listOf(
            "Menyederhanakan header total harian pada Tab Transaksi dari dua angka pemasukan dan pengeluaran yang bersebelahan menjadi satu ringkasan bersih harian (Pemasukan dikurangi Pengeluaran), misalnya +Rp 4.975.000 saat hari itu untung atau -Rp 45.000 saat didominasi pengeluaran.",
            "Menyelaraskan strip ringkasan hasil filter aktif dengan format ringkasan bersih bertanda (+ hijau untuk surplus, - merah untuk defisit, dan Rp 0 netral untuk impas).",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.9.3",
        title = "Beranda 4 Blok Ringkas & Kartu Analitik Terpadu (Tren / Kategori)",
        notes = listOf(
            "Menghilangkan kotak bertumpuk pada Beranda dengan merapikan seluruh tampilan ke 4 bagian utama tanpa menghapus satu fitur pun: header sapaan terbuka + pill Total Saldo Dompet, kartu Hero Arus Kas terpadu (kontrol periode, navigasi bulan, pengeluaran, rem belanja harian, serta kaki pemasukan & sisa aman), kartu Smart Insight + Bedah dengan Gemini yang ramping, serta 1 kartu Analitik ber-tab (Tren / Kategori).",
            "Menyelaraskan indeks pemicu PinnedCashflowStickyHeader ke baris kartu Hero Arus Kas terbaru agar transisi scroll ke header ringkas tetap responsif.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.9.2",
        title = "Icon Resmi Dompet V Lipat Liquid Glass & Paket Rilis Play Store (.aab)",
        notes = listOf(
            "Memasang icon resmi Valry terbaru (Crisp B2-A) berbentuk dompet lipat V dua lapis berbahan MD3 Periwinkle-Indigo yang memudar menuju Liquid Glass dan tab pengunci pada Adaptive Icon, mipmap berbagai kepadatan, Monochrome Themed Icon (Android 13 sampai 17), notifikasi, serta layar login.",
            "Menyediakan paket distribusi terpisah github dan playstore (targetSdk 36, Android App Bundle .aab resmi, serta PNG 512x512) yang menghapus izin REQUEST_INSTALL_PACKAGES serta menyembunyikan updater APK mandiri khusus pada build Play Store agar lolos kebijakan Google Play.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.9.1",
        title = "Empty State Beranda Khusus Tamu & Bentuk MD3 di Tab Transaksi",
        notes = listOf(
            "Menyembunyikan tombol Muat Contoh Data saat pengguna masuk langsung menggunakan akun Google sehingga layar Beranda tetap fokus pada tombol Catat Transaksi Pertama; tombol contoh data tetap hadir khusus di Mode Tamu.",
            "Memposisikan tampilan Belum ada transaksi (dan hasil filter kosong) tepat di tengah layar Tab Transaksi serta membalut ikon dengan bentuk berlapis MD3 Expressive seperti Beranda.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.9.0",
        title = "Mode Tamu (Guest Login) & Migrasi Data ke Akun Google",
        notes = listOf(
            "Menambahkan tombol Masuk sebagai Tamu di halaman login beserta lembar pengenalan dan disclaimer penyimpanan lokal agar pengguna baru bisa langsung mencoba seluruh fitur tanpa login Gmail terlebih dahulu.",
            "Menambahkan banner pengingat di Tab Me bahwa catatan Mode Tamu tersimpan lokal di HP saja dan tidak otomatis ikut terbawa bila berganti perangkat atau menghapus aplikasi sebelum menghubungkan akun Google.",
            "Menghadirkan alur Hubungkan Akun Google (langsung dari Tab Me atau halaman login) dengan pilihan Bawa Data Lokal ke Database Cloud Firestore atau Mulai Bersih, lengkap dengan penggabungan aman dompet, kategori, transaksi, dan anggaran.",
            "Memperbarui Ketentuan Penggunaan dan Kebijakan Privasi agar transparan mengenai penyimpanan lokal Mode Tamu serta hak kontrol migrasi saat naik ke akun Google.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.8.3",
        title = "Perbaikan Tampilan Tombol Transfer & Aksi Dompet",
        notes = listOf(
            "Menyeimbangkan proporsi bobot tombol serta merapikan padding pada kartu detail dompet agar tulisan Transfer, Ubah, dan Riwayat selalu tampil 1 baris utuh tanpa terpotong di layar sempit maupun lebar.",
            "Memastikan label tombol aksi pada lembar pindah saldo / tutup dompet tampil satu baris rapi tanpa terpotong.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.8.2",
        title = "Pilihan Pindah Saldo Sebelum Hapus atau Arsip Dompet",
        notes = listOf(
            "Menghadirkan lembar konfirmasi interaktif saat menghapus dompet yang masih memiliki saldo aktif agar pengguna bisa memilih Pindahkan Saldo ke dompet lain terlebih dahulu atau Arsipkan Saja langsung.",
            "Mendukung pemilihan dompet tujuan beserta pratinjau saldo setelah transfer, opsi Ubah Nominal sebagian, serta penyimpanan transaksi pindah saldo dan pengarsipan secara atomik.",
            "Menampilkan ikon dan saldo tiap dompet pada bagian Dompet Diarsipkan serta melokalkan notifikasi hapus/arsip/pulihkan ke Bahasa Indonesia dan Inggris.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.8.1",
        title = "Integrasi Firebase App Check (Play Integrity) untuk Deep Gemini Analysis",
        notes = listOf(
            "Menghubungkan Firebase App Check Play Integrity (build rilis) dan Debug provider (build debug) di ValryApp agar permintaan ke Firebase AI Logic terverifikasi otomatis.",
            "Menambahkan dukungan token single-use jika Replay Protection diaktifkan di Firebase Console serta pesan panduan App Check saat verifikasi proyek sedang diproses.",
            "Mempercepat fallback lokal pada kondisi offline atau App Check belum aktif tanpa mengulang seluruh daftar model cadangan.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.8.0",
        title = "Smart Insight Lokal & Deep Gemini Analysis Gratis via Firebase AI Logic",
        notes = listOf(
            "Menghadirkan kartu Smart Insight di Beranda yang berjalan 100% lokal (0 pemanggilan API, siap offline, dan menghormati mode privasi mata) untuk membaca kategori pengeluaran terbesar, laju belanja 7 hari, tagihan dekat jatuh tempo, dan rem belanja harian.",
            "Menambahkan Deep Gemini Analysis (Firebase AI Logic · Gemini Developer API gratis tanpa billing) dengan morfing halus ke lembar analisis 3 lensa: Arus Kas, Audit Hemat, dan Strategi Tabung, lengkap dengan streaming teks langsung dan penyorotan angka Rupiah/persentase.",
            "Menerapkan proteksi anti-kuota berlapis: ringkasan angka pra-hitung (< 280 token per permintaan), kaskade otomatis 4 model gratis (Gemini 3.5 Flash-Lite -> 3.8 Flash -> 4 Hydrogen -> 2.5 Flash-Lite), cache perangkat berbasis sidik jari transaksi (0 kuota saat dibuka ulang), serta Diagnosis Lokal Terverifikasi sebagai cadangan saat offline atau kuota sedang penuh.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.7.1",
        title = "Selisih Total Akurat, Kartu Sapaan Personal, Preview Liquid Glass & Mode Hari Ini",
        notes = listOf(
            "Memperbaiki perhitungan mode Total agar menampilkan selisih bersih Pemasukan dikurangi Pengeluaran (+/-Rp) pada kartu Total, tooltip grafik, dan tengah donat Masuk - Keluar.",
            "Memperbesar Kartu Sapaan Beranda dengan tanggal hari ini, nama profil lengkap hingga 2 baris tanpa terpotong, avatar 52dp, serta pintasan ringkas pengeluaran hari ini & tombol Catat.",
            "Menghadirkan contoh live interaktif Liquid Glass Dock (Haze 2.2.0) pada Onboarding Step 2 dan Pengaturan Liquid Glass agar perbedaan Frosted, Seimbang, dan Crystal langsung terlihat.",
            "Menambahkan periode Hari Ini (Today) dengan grafik tren 4 jam (00:00 sampai 20:00) dan kartu rem belanja harian berbasis sisa anggaran bulanan atau rata-rata 7 hari terakhir.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.7.0",
        title = "Anti-Minus Dompet, Grafik Total 2 Garis, Harmonisasi Perencanaan, Pengingat Custom & Hapus Transaksi",
        notes = listOf(
            "Menjaga saldo dompet agar tidak pernah minus saat tambah/edit pengeluaran, transfer antar dompet, pembayaran tagihan, atau menurunkan saldo awal dompet dengan pesan error nominal kurang secara langsung.",
            "Menambahkan mode Total (= Pemasukan + Pengeluaran) di Analitik Beranda berupa grafik 2 garis Pemasukan & Pengeluaran dan diagram donat 2 bagian Masuk vs Keluar.",
            "Menyelaraskan Tab Perencanaan: seluruh form Anggaran, Tagihan, Tujuan, Setoran Tujuan, dan Transfer Dompet kini memakai keyboard numerik bawaan HP, selector picker ringkas, animasi transisi mulus antar sub-tab, serta dukungan sembunyikan saldo (mata privasi).",
            "Menghadirkan pengingat harian dengan pilihan jam & menit bebas (HH:mm) plus 3 template cepat (08:00, 13:00, 20:30).",
            "Menambahkan opsi Hapus Data Transaksi pada Manajemen Data di Tab Me lengkap dengan lembar konfirmasi dan pembersihan lokal + Cloud Firestore tanpa menghapus dompet, kategori, anggaran, atau tujuan tabungan.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.6.1",
        title = "Perbaikan Crash Sinkronisasi Login & Login Minimalis",
        notes = listOf(
            "Memperbaiki bug force close setelah login ketika data transaksi lokal disinkronkan ke Room SQLite menggunakan strategi upsert non-destruktif yang menjaga relasi kategori dan dompet.",
            "Menambahkan pelindung coroutine dan pembatasan rekonsiliasi hapus hanya untuk snapshot server Firestore agar cache offline tidak memicu penghapusan atau error fatal saat startup.",
            "Merombak total tampilan Login & Sign Up agar lebih ringkas dan minimalis dengan logo serta nama Valry menonjol di tengah layar.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.6.0",
        title = "Login & Sync Cloud Gmail, Tab Me, Keyboard HP & Dompet Ringkas",
        notes = listOf(
            "Menghubungkan Login & Sign Up wajib Gmail ke Firebase Auth + Cloud Firestore dengan pemeriksaan email terdaftar dan sapaan nama panggilan otomatis dari Gmail.",
            "Menambahkan pengenalan interaktif (Onboarding) seusai Sign Up: edit profil, tema terang/gelap/sistem & Liquid Glass live preview, saldo awal dompet, dan target anggaran bulanan.",
            "Mengaktifkan penyimpanan offline-first (Room SQLite + outbox antrean otomatis) agar transaksi offline langsung tersinkron ke Firebase saat internet tersedia kembali.",
            "Mengganti numpad kustom di Add Transaksi & Add Dompet menjadi input langsung keyboard numerik HP serta merapikan warna & ikon dompet ke dalam picker sheet.",
            "Memperbarui Tab Pengaturan menjadi Tab Me lengkap dengan foto profil Google, Ringkasan Finansialku, Pengingat Harian, Privasi Otomatis, serta Terms of Use & Privacy Policy.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.5.1",
        title = "Header Sticky Beranda, Privasi Beranimasi & Refresh Rate Adaptif",
        notes = listOf(
            "Menambahkan transisi scroll mulus pada kartu Pengeluaran & Pemasukan di Beranda agar menyusut lalu menempel sebagai sticky header ringkas di atas layar.",
            "Menghadirkan tombol mata privasi beranimasi di Beranda dan menyamakan animasi buka-tutup nominal di seluruh metrik Beranda (ringkasan, dompet, tren harian, donat kategori) dan Tab Dompet.",
            "Mengaktifkan dukungan refresh rate adaptif (90Hz / 120Hz / 144Hz / LTPO) mengikuti mode layar dan pengaturan perangkat serta tetap hemat saat Battery Saver aktif.",
            "Mengganti pemilih ganda Pengeluaran/Pemasukan di sheet transaksi dan kategori menjadi badge status kontekstual sesuai anak FAB Speed-Dial yang dipilih.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.5.0",
        title = "Nominal Merah, Liquid Glass Speed-Dial & Pengaturan Ringkas Bilingual",
        notes = listOf(
            "Menampilkan warna merah semantik untuk seluruh nominal pengeluaran harian dan angka aktif di form transaksi.",
            "Menyederhanakan pemilihan Kategori (dengan pengelompokan Pengeluaran/Pemasukan) dan Sumber Dompet menjadi 1 baris ringkas yang membuka sheet khusus.",
            "Mengupgrade seluruh tombol aksi mengambang dan pill Search menjadi Accent-Tinted Liquid Glass Haze 2.2.0 dengan tombol + Speed-Dial Pengeluaran/Pemasukan.",
            "Mengelompokkan menu Tab Pengaturan ke bottom sheet khusus serta menambahkan pilihan Bahasa Indonesia dan English aktif menyeluruh.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.4.3",
        title = "Dark Mode, Kontrol Liquid Glass & Animasi Hapus ke Tong Sampah",
        notes = listOf(
            "Memperbaiki background Tab Transaksi agar tetap gelap konsisten saat Mode Aplikasi Gelap aktif di sistem Terang.",
            "Menyelaraskan mode malam dock Liquid Glass Haze 2.2.0 dengan tema aplikasi dan menambahkan slider plus preset Frosted, Seimbang, serta Crystal di Pengaturan.",
            "Memperbaiki sensitivitas geser untuk hapus transaksi menjadi 68% lebar kartu disertai animasi tutup tong sampah terbuka dan kartu meluncur masuk ke tong sampah.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.4.2",
        title = "Pembaruan Langsung & Kunci Rilis Permanen",
        notes = listOf(
            "Menambahkan kunci tanda tangan rilis permanen di CI sehingga seluruh pembaruan mulai v1.4.2+ bisa langsung di-install tanpa uninstall.",
            "Menambahkan fitur Periksa Pembaruan di Tab Pengaturan untuk cek rilis GitHub terbaru, unduh APK dengan progres langsung + verifikasi SHA-256, dan langsung pasang.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.4.1",
        title = "Filter Transaksi Ringkas & Floating Search",
        notes = listOf(
            "Menyederhanakan bagian atas Tab Transaksi menjadi 1 baris pill filter (Semua, Kategori, Periode, Dompet) yang membuka bottom sheet interaktif.",
            "Menambahkan pill Search mengambang di tengah bawah di atas dock navigasi yang sembunyi otomatis saat scroll dan muncul kembali 0,8 detik setelah berhenti.",
            "Menambahkan 6 mode filter periode transaksi (Semua, Bulan Ini, Bulan-Tahun, Tahun, Tanggal, Rentang) dan grid pilih multi-kategori.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.4.0",
        title = "5-Tab, Dompet, Perencanaan & Pengaturan",
        notes = listOf(
            "Menambahkan Tab Dompet dengan Total Saldo, toggle privasi mata, transfer antar dompet, dan pengurutan akun.",
            "Menambahkan Tab Perencanaan untuk mengelola Anggaran bulanan, Tagihan rutin, dan Tujuan tabungan.",
            "Memindahkan riwayat ke Tab Transaksi dengan pencarian, filter periode, dompet, kategori, dan urutan.",
            "Menggabungkan Beranda dengan Analitik disertai sapaan waktu dan avatar profil standar.",
            "Memindahkan pengaturan tema (Mode Aplikasi, Dynamic Color, Warna Aksen) dan Kelola Kategori ke Tab Pengaturan plus ekspor CSV.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.3.1",
        title = "120Hz Dock Drag, Zero-Bleed Pager & R8 Release",
        notes = listOf(
            "Memperbaiki pill navigasi Liquid Glass agar tidak tersangkut saat digeser.",
            "Menghilangkan bocoran tepi halaman pada HorizontalPager dan memperhalus animasi filter.",
            "Mengaktifkan R8 minify + shrinkResources sehingga ukuran APK jauh lebih ringkas.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.3.0",
        title = "Odometer Angka & Fluid Morph Sheet",
        notes = listOf(
            "Menambahkan animasi digit per-karakter di draw-phase serta transisi bottom sheet container morph.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.2.0",
        title = "Android 17 Material 3 Expressive + Haze 2.2.0",
        notes = listOf(
            "Merancang ulang palet Slate-Indigo + Material You, Connected Group Geometry, dan Liquid Glass Haze 2.2.0.",
        ),
    ),
)

@Composable
fun ChangelogSheet(
    onClose: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = tr("Catatan Rilis Valry", "Valry Release Notes"),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )

        releaseHistory.forEach { entry ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${entry.version} · ${entry.title}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    entry.notes.forEach { line ->
                        Text(
                            text = "- $line",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Button(
            onClick = onClose,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(20.dp),
        ) {
            Text(tr("Tutup", "Close"), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun AppUpdateSheet(
    state: AppUpdateUiState,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: (AppReleaseInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val lang = ValryThemeTokens.language
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = tr("Pembaruan Aplikasi", "App Updates"),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            TextButton(
                onClick = onCheckUpdates,
                enabled = state !is AppUpdateUiState.Checking && state !is AppUpdateUiState.Downloading,
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                Text(
                    text = tr("Periksa Ulang", "Recheck"),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(
                            "Terpasang: Valry v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            "Installed: Valry v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (BuildConfig.ENABLE_SELF_UPDATE) {
                            tr(
                                "Pembaruan v1.4.2+ memakai kunci rilis permanen sehingga data lokal tetap aman.",
                                "Updates since v1.4.2 use a permanent release key so local data upgrades in-place.",
                            )
                        } else {
                            tr(
                                "Pembaruan resmi dipasang melalui Google Play Store agar data lokal & akun tetap aman.",
                                "Official updates install via Google Play Store so your local data and account stay safe.",
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        when (state) {
            AppUpdateUiState.Idle,
            AppUpdateUiState.Checking,
            -> {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            strokeWidth = 3.dp,
                        )
                        Column {
                            Text(
                                text = tr("Memeriksa rilis terbaru...", "Checking for latest release..."),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (BuildConfig.ENABLE_SELF_UPDATE) {
                                    tr(
                                        "Menghubungi GitHub Releases untuk mengecek pembaruan APK.",
                                        "Contacting GitHub Releases to check for APK updates.",
                                    )
                                } else {
                                    tr(
                                        "Memeriksa versi terbaru & catatan rilis untuk Google Play.",
                                        "Checking the latest version and release notes for Google Play.",
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            is AppUpdateUiState.UpToDate -> {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = valryColors.positiveContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = valryColors.positive,
                            modifier = Modifier.size(26.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Valry sudah versi terbaru", "Valry is up to date"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = valryColors.positive,
                            )
                            Text(
                                text = if (BuildConfig.ENABLE_SELF_UPDATE) {
                                    tr(
                                        "Rilis ${state.latestRelease.tagName} adalah versi paling baru di GitHub.",
                                        "Release ${state.latestRelease.tagName} is the latest version on GitHub.",
                                    )
                                } else {
                                    tr(
                                        "Rilis ${state.latestRelease.tagName} adalah versi terbaru saat ini.",
                                        "Release ${state.latestRelease.tagName} is the latest available version.",
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { PlayStoreHelper.openPlayStoreListing(context) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shop,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr("Buka di Google Play", "Open on Google Play"),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                Button(
                    onClick = onClose,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Text(tr("Tutup", "Close"), style = MaterialTheme.typography.labelLarge)
                }
            }

            is AppUpdateUiState.UpdateAvailable -> {
                val release = state.release
                val sizeLabel = AppVersionHelper.formatFileSize(release.apkSizeBytes)

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = tr("Tersedia ${release.tagName}", "Available ${release.tagName}"),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Text(
                                text = if (BuildConfig.ENABLE_SELF_UPDATE) sizeLabel else "Google Play",
                                style = numericType.labelMetric,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        if (release.releaseNotes.isNotBlank()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp)
                                    .verticalScroll(rememberScrollState()),
                            ) {
                                Text(
                                    text = release.releaseNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                if (BuildConfig.ENABLE_SELF_UPDATE) {
                    Button(
                        onClick = { onDownloadUpdate(release) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr("Unduh & Pasang ($sizeLabel)", "Download & Install ($sizeLabel)"),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    OutlinedButton(
                        onClick = { PlayStoreHelper.openPlayStoreListing(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shop,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr("Buka di Google Play", "Open on Google Play"),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    Text(
                        text = tr(
                            "Pindah dari APK GitHub ke Play Store memerlukan login Google atau ekspor CSV lalu uninstall APK GitHub (kunci sertifikat berbeda).",
                            "Switching from the GitHub APK to Play Store requires Google sign-in or CSV export and uninstalling the GitHub APK (different signing keys).",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    TextButton(
                        onClick = { uriHandler.openUri(release.htmlUrl) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInBrowser,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("Buka Halaman Rilis", "Open Release Page"), style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    Button(
                        onClick = { PlayStoreHelper.openPlayStoreListing(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shop,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr("Perbarui di Google Play", "Update on Google Play"),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    Text(
                        text = tr(
                            "Jika tombol Update belum tampil di Google Play, tunggu beberapa jam sampai peninjauan rilis selesai.",
                            "If the Update button is not shown on Google Play yet, wait a few hours for release review to finish.",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            is AppUpdateUiState.Downloading -> {
                val hasTotal = state.totalBytes > 0L
                val fraction = if (hasTotal) {
                    (state.downloadedBytes.toFloat() / state.totalBytes.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                val percent = (fraction * 100f).roundToInt().coerceIn(0, 100)

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = tr(
                                "Mengunduh ${state.release.apkFileName}...",
                                "Downloading ${state.release.apkFileName}...",
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (hasTotal && animationsEnabled) {
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(100.dp)),
                            )
                        } else if (hasTotal) {
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(100.dp)),
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(100.dp)),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (hasTotal) "$percent%" else tr("Mengunduh...", "Downloading..."),
                                style = numericType.labelMetric,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = if (hasTotal) {
                                    "${AppVersionHelper.formatFileSize(state.downloadedBytes)} / ${AppVersionHelper.formatFileSize(state.totalBytes)}"
                                } else {
                                    AppVersionHelper.formatFileSize(state.downloadedBytes)
                                },
                                style = numericType.labelMetric,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onCancelDownload,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Text(tr("Batalkan Unduhan", "Cancel Download"), style = MaterialTheme.typography.labelLarge)
                }
            }

            is AppUpdateUiState.ReadyToInstall -> {
                var needsPermission by remember(state.apkFile) {
                    mutableStateOf(!ApkInstallHelper.canRequestPackageInstalls(context))
                }
                var installFeedback by remember(state.apkFile) { mutableStateOf<String?>(null) }

                fun tryLaunchInstaller() {
                    if (ApkInstallHelper.canRequestPackageInstalls(context)) {
                        needsPermission = false
                        ApkInstallHelper.launchPackageInstaller(context, state.apkFile)
                            .onSuccess {
                                installFeedback = lang.pick(
                                    "Pemasang Android dibuka. Ketuk Perbarui atau Instal pada dialog sistem.",
                                    "Android installer opened. Tap Update or Install in the system prompt.",
                                )
                            }
                            .onFailure { err ->
                                installFeedback = err.localizedMessage ?: lang.pick(
                                    "Gagal membuka pemasang sistem Android.",
                                    "Unable to launch the Android system installer.",
                                )
                            }
                    } else {
                        needsPermission = true
                        installFeedback = lang.pick(
                            "Aktifkan izin \"Izinkan dari sumber ini\" untuk Valry terlebih dahulu.",
                            "Enable \"Allow from this source\" for Valry first.",
                        )
                    }
                }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult(),
                ) {
                    val allowed = ApkInstallHelper.canRequestPackageInstalls(context)
                    needsPermission = !allowed
                    if (allowed) {
                        tryLaunchInstaller()
                    }
                }

                LaunchedEffect(state.installTriggerId, state.apkFile) {
                    if (state.installTriggerId > 0) {
                        tryLaunchInstaller()
                    }
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (needsPermission) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        valryColors.positiveContainer
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.InstallMobile,
                            contentDescription = null,
                            tint = if (needsPermission) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                valryColors.positive
                            },
                            modifier = Modifier.size(26.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (needsPermission) {
                                    tr("Izin pemasangan diperlukan", "Install permission required")
                                } else {
                                    tr(
                                        "APK ${state.release.tagName} siap dipasang",
                                        "APK ${state.release.tagName} ready to install",
                                    )
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (needsPermission) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    valryColors.positive
                                },
                            )
                            Text(
                                text = installFeedback ?: if (needsPermission) {
                                    tr(
                                        "Android meminta izin satu kali agar Valry bisa membuka pemasang pembaruan.",
                                        "Android requires a one-time permission so Valry can launch updates.",
                                    )
                                } else {
                                    tr(
                                        "Berkas terverifikasi SHA-256 dan siap dipasang langsung.",
                                        "SHA-256 verified and ready for direct install.",
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        if (needsPermission && !ApkInstallHelper.canRequestPackageInstalls(context)) {
                            permissionLauncher.launch(ApkInstallHelper.createManageUnknownAppSourcesIntent(context))
                        } else {
                            tryLaunchInstaller()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text(
                        text = if (needsPermission) {
                            tr("Izinkan & Pasang Sekarang", "Allow & Install Now")
                        } else {
                            tr("Pasang Sekarang (${state.release.tagName})", "Install Now (${state.release.tagName})")
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                OutlinedButton(
                    onClick = { uriHandler.openUri(state.release.htmlUrl) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInBrowser,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(tr("Buka Halaman Rilis", "Open Release Page"), style = MaterialTheme.typography.labelLarge)
                }
            }

            is AppUpdateUiState.Error -> {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(24.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Pembaruan gagal diproses", "Update failed"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        val release = state.retryRelease
                        if (release != null) {
                            onDownloadUpdate(release)
                        } else {
                            onCheckUpdates()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Text(tr("Coba Lagi", "Retry"), style = MaterialTheme.typography.labelLarge)
                }

                if (BuildConfig.ENABLE_SELF_UPDATE) {
                    OutlinedButton(
                        onClick = { uriHandler.openUri(state.fallbackUrl) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInBrowser,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("Unduh Manual di Browser", "Download Manually in Browser"), style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    OutlinedButton(
                        onClick = { PlayStoreHelper.openPlayStoreListing(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shop,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("Buka di Google Play", "Open on Google Play"), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun AppearanceSettingsSheet(
    preferencesController: ValryPreferencesController,
    onShowMessage: (String) -> Unit,
    onClose: () -> Unit,
    initialTab: Int = 0,
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    val prefs = preferencesController.preferences

    val themeTabLabel = tr("Tema & Warna", "Theme & Colors")
    val glassTabLabel = tr("Liquid Glass", "Liquid Glass")

    Column(modifier = Modifier.fillMaxWidth()) {
        ExpressiveSegmentedControl(
            items = listOf(0, 1),
            selectedItem = selectedTab,
            onItemSelected = { selectedTab = it },
            label = { tab -> if (tab == 0) themeTabLabel else glassTabLabel },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 12.dp),
        )

        if (selectedTab == 0) {
            ThemeSettingsSheet(
                preferencesController = preferencesController,
                onShowMessage = onShowMessage,
                onClose = onClose,
            )
        } else {
            LiquidGlassSettingsSheet(
                glassIntensity = prefs.glassIntensity,
                onUpdateGlassIntensity = preferencesController.onUpdateGlassIntensity,
                onClose = onClose,
            )
        }
    }
}

@Composable
fun UpdatesAndChangelogSheet(
    updateState: AppUpdateUiState,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: (AppReleaseInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onClose: () -> Unit,
    initialTab: Int = 0,
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    val updatesTabLabel = tr("Pembaruan", "Updates")
    val changelogTabLabel = tr("Catatan Rilis", "Release Notes")

    Column(modifier = Modifier.fillMaxWidth()) {
        ExpressiveSegmentedControl(
            items = listOf(0, 1),
            selectedItem = selectedTab,
            onItemSelected = { selectedTab = it },
            label = { tab -> if (tab == 0) updatesTabLabel else changelogTabLabel },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 12.dp),
        )

        if (selectedTab == 0) {
            AppUpdateSheet(
                state = updateState,
                onCheckUpdates = onCheckUpdates,
                onDownloadUpdate = onDownloadUpdate,
                onCancelDownload = onCancelDownload,
                onClose = onClose,
            )
        } else {
            ChangelogSheet(onClose = onClose)
        }
    }
}

