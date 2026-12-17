package com.valry.app.ui.settings

import android.animation.ValueAnimator
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.valry.app.BuildConfig
import com.valry.app.core.designsystem.component.ExpressiveSegmentedControl
import com.valry.app.core.designsystem.motion.BoundsHolder
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryAccentSeed
import com.valry.app.core.designsystem.theme.ValryPreferencesController
import com.valry.app.core.designsystem.theme.ValryThemeMode
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.util.GreetingHelper
import com.valry.app.domain.update.AppVersionHelper
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    preferencesController: ValryPreferencesController,
    onOpenProfileEditor: (Rect?) -> Unit,
    onOpenCategories: (Rect?) -> Unit,
    onOpenAppUpdate: (Rect?) -> Unit,
    onOpenChangelog: (Rect?) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val prefs = preferencesController.preferences
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val systemDark = isSystemInDarkTheme()
    val isDark = when (prefs.themeMode) {
        ValryThemeMode.SYSTEM -> systemDark
        ValryThemeMode.LIGHT -> false
        ValryThemeMode.DARK -> true
    }
    val bottomNavReserve = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 104.dp

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val csv = viewModel.exportTransactionsCsv()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(csv.toByteArray(Charsets.UTF_8))
                        } ?: error("OutputStream null")
                    }.isSuccess
                }
                onShowMessage(
                    if (ok) {
                        "Transaksi berhasil diekspor ke CSV"
                    } else {
                        "Gagal menyimpan berkas CSV"
                    },
                )
            }
        }
    }

    val profileBounds = remember { BoundsHolder() }
    val categoryBounds = remember { BoundsHolder() }
    val updateBounds = remember { BoundsHolder() }
    val changelogBounds = remember { BoundsHolder() }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 12.dp,
            bottom = bottomNavReserve,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "settings_header") {
            Text(
                text = "Pengaturan",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        item(key = "section_account") {
            val initial = remember(prefs.displayName) { GreetingHelper.avatarInitial(prefs.displayName) }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SettingsSectionHeader("Akun")
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { profileBounds.rect = it.boundsInRoot() }
                        .tactilePress(pressedScale = 0.985f, withHaptic = true) {
                            onOpenProfileEditor(profileBounds.rect)
                        },
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (initial != null) {
                                Text(
                                    text = initial,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = prefs.displayName.ifBlank { "Pengguna Valry" },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Profil lokal · Sinkronisasi akun segera hadir",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Ubah nama tampilan",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item(key = "section_appearance") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SettingsSectionHeader("Tampilan dan tema")
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SettingsIconBadge(
                                    icon = Icons.Rounded.Brightness6,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    iconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Mode Aplikasi",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = prefs.themeMode.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            ExpressiveSegmentedControl(
                                items = ValryThemeMode.entries,
                                selectedItem = prefs.themeMode,
                                onItemSelected = preferencesController.onSelectThemeMode,
                                label = { it.label },
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SettingsIconBadge(
                                    icon = Icons.Rounded.Palette,
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    iconColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Dynamic Color",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "Ambil warna dari wallpaper (Android 12+)",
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
                                                "Dynamic Color diaktifkan"
                                            } else {
                                                "Menggunakan palet ${prefs.accentSeed.label}"
                                            },
                                        )
                                    },
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SettingsIconBadge(
                                    icon = Icons.Rounded.ColorLens,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    iconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Accent Color",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (prefs.dynamicColorEnabled) {
                                            "Ketuk warna untuk memakai palet Valry"
                                        } else {
                                            "Aktif: ${prefs.accentSeed.label}"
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
                                    onShowMessage("Palet ${seed.label} diterapkan")
                                },
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val glassPercent = (prefs.glassIntensity * 100f).roundToInt().coerceIn(0, 100)
                            val glassModeLabel = when {
                                prefs.glassIntensity < 0.35f -> "Frosted halus · Blur pekat"
                                prefs.glassIntensity <= 0.70f -> "Seimbang · Refraksi lembut"
                                else -> "Crystal Liquid · Refraksi & kilau tajam"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SettingsIconBadge(
                                    icon = Icons.Rounded.WaterDrop,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    iconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Efek Liquid Glass",
                                        style = MaterialTheme.typography.titleSmall,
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
                                    style = ValryThemeTokens.numeric.labelMetric,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }

                            val sliderState = rememberSliderState(
                                value = prefs.glassIntensity,
                            )
                            LaunchedEffect(prefs.glassIntensity) {
                                if (abs(sliderState.value - prefs.glassIntensity) > 0.005f) {
                                    sliderState.value = prefs.glassIntensity
                                }
                            }
                            Slider(
                                state = sliderState,
                                onValueChange = { next ->
                                    sliderState.value = next
                                    preferencesController.onUpdateGlassIntensity(next)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .semantics {
                                        contentDescription = "Intensitas efek Liquid Glass $glassPercent persen"
                                    },
                            )

                            val presets = listOf(
                                "Frosted" to 0.22f,
                                "Seimbang" to 0.52f,
                                "Crystal" to 0.84f,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                presets.forEach { (presetLabel, presetValue) ->
                                    val isActive = prefs.glassIntensity in (presetValue - 0.06f)..(presetValue + 0.06f)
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
                                                onClick = { preferencesController.onUpdateGlassIntensity(presetValue) },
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
                        }
                    }
                }
            }
        }

        item(key = "section_data_management") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SettingsSectionHeader("Manajemen data")
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsActionRow(
                        icon = Icons.Rounded.Category,
                        title = "Kelola Kategori",
                        subtitle = "Tambah, ubah, atau arsipkan kategori transaksi",
                        containerShape = RoundedCornerShape(
                            topStart = 24.dp,
                            topEnd = 24.dp,
                            bottomStart = 6.dp,
                            bottomEnd = 6.dp,
                        ),
                        iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = { onOpenCategories(categoryBounds.rect) },
                        modifier = Modifier.onGloballyPositioned { categoryBounds.rect = it.boundsInRoot() },
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.FileDownload,
                        title = "Ekspor Transaksi ke CSV",
                        subtitle = "Simpan seluruh catatan ke berkas spreadsheet",
                        containerShape = RoundedCornerShape(
                            topStart = 6.dp,
                            topEnd = 6.dp,
                            bottomStart = 24.dp,
                            bottomEnd = 24.dp,
                        ),
                        iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                        onClick = {
                            val fileName = "valry-transaksi-${LocalDate.now()}.csv"
                            csvLauncher.launch(fileName)
                        },
                    )
                }
            }
        }

        item(key = "section_about") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SettingsSectionHeader("Tentang")
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val (updateSubtitle, updateBadge) = when (val state = updateState) {
                        AppUpdateUiState.Idle -> "Cek & pasang pembaruan langsung dari GitHub" to null
                        AppUpdateUiState.Checking -> "Memeriksa pembaruan terbaru..." to null
                        is AppUpdateUiState.UpToDate -> "Sudah versi terbaru (v${state.currentVersion})" to null
                        is AppUpdateUiState.UpdateAvailable -> {
                            val size = AppVersionHelper.formatFileSize(state.release.apkSizeBytes)
                            "Versi baru ${state.release.tagName} tersedia ($size)" to "Baru"
                        }
                        is AppUpdateUiState.Downloading -> {
                            val pctText = if (state.totalBytes > 0L) {
                                val pct = ((state.downloadedBytes.toDouble() / state.totalBytes) * 100.0)
                                    .roundToInt()
                                    .coerceIn(0, 100)
                                " ($pct%)"
                            } else {
                                ""
                            }
                            "Mengunduh ${state.release.tagName}$pctText..." to null
                        }
                        is AppUpdateUiState.ReadyToInstall -> "APK ${state.release.tagName} siap dipasang" to "Siap"
                        is AppUpdateUiState.Error -> "Gagal memeriksa pembaruan · Ketuk untuk coba lagi" to null
                    }

                    SettingsActionRow(
                        icon = Icons.Rounded.SystemUpdate,
                        title = "Periksa Pembaruan",
                        subtitle = updateSubtitle,
                        containerShape = RoundedCornerShape(
                            topStart = 24.dp,
                            topEnd = 24.dp,
                            bottomStart = 6.dp,
                            bottomEnd = 6.dp,
                        ),
                        iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = { onOpenAppUpdate(updateBounds.rect) },
                        modifier = Modifier.onGloballyPositioned { updateBounds.rect = it.boundsInRoot() },
                        trailingBadge = updateBadge,
                    )

                    SettingsActionRow(
                        icon = Icons.Rounded.Description,
                        title = "Catatan Rilis",
                        subtitle = "Valry v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) · Offline-first",
                        containerShape = RoundedCornerShape(
                            topStart = 6.dp,
                            topEnd = 6.dp,
                            bottomStart = 24.dp,
                            bottomEnd = 24.dp,
                        ),
                        iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = { onOpenChangelog(changelogBounds.rect) },
                        modifier = Modifier.onGloballyPositioned { changelogBounds.rect = it.boundsInRoot() },
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
private fun SettingsIconBadge(
    icon: ImageVector,
    containerColor: Color,
    iconColor: Color,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    containerShape: RoundedCornerShape,
    iconContainerColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingBadge: String? = null,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .tactilePress(pressedScale = 0.985f, withHaptic = true, onClick = onClick),
        shape = containerShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsIconBadge(
                icon = icon,
                containerColor = iconContainerColor,
                iconColor = iconTint,
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (trailingBadge != null) {
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.padding(end = 6.dp),
                ) {
                    Text(
                        text = trailingBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AccentSeedPickerRow(
    selectedSeed: ValryAccentSeed,
    dynamicColorActive: Boolean,
    isDark: Boolean,
    onSelectSeed: (ValryAccentSeed) -> Unit,
) {
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ValryAccentSeed.entries.forEach { seed ->
            val isSelected = !dynamicColorActive && seed == selectedSeed
            val swatchColor = if (isDark) seed.previewDark else seed.previewLight
            val corner by animateDpAsState(
                targetValue = if (isSelected) 24.dp else 14.dp,
                animationSpec = MotionSpecs.ShapeMorphSpring,
                label = "accent_seed_corner",
            )
            val borderColor by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                animationSpec = MotionSpecs.gentleSpring(),
                label = "accent_seed_border",
            )

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .tactilePress(withHaptic = true, onClick = { onSelectSeed(seed) })
                    .semantics {
                        role = Role.RadioButton
                        selected = isSelected
                        contentDescription = "Aksen ${seed.label}"
                    },
                shape = RoundedCornerShape(if (animationsEnabled) corner else 14.dp),
                color = swatchColor,
                border = if (isSelected) BorderStroke(2.dp, borderColor) else null,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = if (isDark) Color(0xFF121318) else Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}
