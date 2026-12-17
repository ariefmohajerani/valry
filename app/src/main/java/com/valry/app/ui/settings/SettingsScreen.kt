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
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.valry.app.core.designsystem.motion.BoundsHolder
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryAccentSeed
import com.valry.app.core.designsystem.theme.ValryPreferencesController
import com.valry.app.core.designsystem.theme.ValryThemeMode
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.groupedItemShape
import com.valry.app.core.i18n.localizedLabel
import com.valry.app.core.i18n.pick
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.GreetingHelper
import com.valry.app.domain.update.AppVersionHelper
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    preferencesController: ValryPreferencesController,
    onOpenProfileEditor: (Rect?) -> Unit,
    onOpenThemeSettings: (Rect?) -> Unit,
    onOpenGlassSettings: (Rect?) -> Unit,
    onOpenLanguageSettings: (Rect?) -> Unit,
    onOpenCategories: (Rect?) -> Unit,
    onOpenAppUpdate: (Rect?) -> Unit,
    onOpenChangelog: (Rect?) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val prefs = preferencesController.preferences
    val lang = ValryThemeTokens.language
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
                        lang.pick("Transaksi berhasil diekspor ke CSV", "Transactions exported to CSV")
                    } else {
                        lang.pick("Gagal menyimpan berkas CSV", "Failed to save CSV file")
                    },
                )
            }
        }
    }

    val profileBounds = remember { BoundsHolder() }
    val themeBounds = remember { BoundsHolder() }
    val glassBounds = remember { BoundsHolder() }
    val languageBounds = remember { BoundsHolder() }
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
                text = tr("Pengaturan", "Settings"),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        item(key = "section_account") {
            val initial = remember(prefs.displayName) { GreetingHelper.avatarInitial(prefs.displayName) }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SettingsSectionHeader(tr("Akun", "Account"))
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
                                text = prefs.displayName.ifBlank { tr("Pengguna Valry", "Valry User") },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = tr(
                                    "Profil lokal · Sinkronisasi akun segera hadir",
                                    "Local profile · Cloud sync coming soon",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = tr("Ubah nama tampilan", "Edit display name"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item(key = "section_appearance_preferences") {
            val themeAccentName = if (prefs.dynamicColorEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                "Dynamic Color"
            } else {
                prefs.accentSeed.label
            }
            val swatchPreviewColor = if (prefs.dynamicColorEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MaterialTheme.colorScheme.primary
            } else if (isDark) {
                prefs.accentSeed.previewDark
            } else {
                prefs.accentSeed.previewLight
            }

            val glassPercent = (prefs.glassIntensity * 100f).roundToInt().coerceIn(0, 100)
            val glassModeShort = when {
                prefs.glassIntensity < 0.35f -> "Frosted"
                prefs.glassIntensity <= 0.70f -> tr("Seimbang", "Balanced")
                else -> "Crystal"
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SettingsSectionHeader(tr("Tampilan & preferensi", "Appearance & preferences"))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsActionRow(
                        icon = Icons.Rounded.ColorLens,
                        title = tr("Tema & Warna", "Theme & Colors"),
                        subtitle = "${prefs.themeMode.localizedLabel(lang)} · $themeAccentName",
                        containerShape = groupedItemShape(0, 3, outerRadius = 24.dp, innerRadius = 6.dp),
                        iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = { onOpenThemeSettings(themeBounds.rect) },
                        modifier = Modifier.onGloballyPositioned { themeBounds.rect = it.boundsInRoot() },
                        trailingContent = {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(swatchPreviewColor),
                            )
                        },
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.WaterDrop,
                        title = tr("Efek Liquid Glass", "Liquid Glass Effect"),
                        subtitle = "$glassModeShort · $glassPercent%",
                        containerShape = groupedItemShape(1, 3, outerRadius = 24.dp, innerRadius = 6.dp),
                        iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = { onOpenGlassSettings(glassBounds.rect) },
                        modifier = Modifier.onGloballyPositioned { glassBounds.rect = it.boundsInRoot() },
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.Language,
                        title = tr("Bahasa", "Language"),
                        subtitle = prefs.language.nativeLabel,
                        containerShape = groupedItemShape(2, 3, outerRadius = 24.dp, innerRadius = 6.dp),
                        iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                        onClick = { onOpenLanguageSettings(languageBounds.rect) },
                        modifier = Modifier.onGloballyPositioned { languageBounds.rect = it.boundsInRoot() },
                    )
                }
            }
        }

        item(key = "section_data_management") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SettingsSectionHeader(tr("Manajemen data", "Data management"))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsActionRow(
                        icon = Icons.Rounded.Category,
                        title = tr("Kelola Kategori", "Manage Categories"),
                        subtitle = tr(
                            "Tambah, ubah, atau arsipkan kategori transaksi",
                            "Add, edit, or archive transaction categories",
                        ),
                        containerShape = groupedItemShape(0, 2, outerRadius = 24.dp, innerRadius = 6.dp),
                        iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = { onOpenCategories(categoryBounds.rect) },
                        modifier = Modifier.onGloballyPositioned { categoryBounds.rect = it.boundsInRoot() },
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.FileDownload,
                        title = tr("Ekspor Transaksi ke CSV", "Export Transactions to CSV"),
                        subtitle = tr(
                            "Simpan seluruh catatan ke berkas spreadsheet",
                            "Save your ledger entries to a spreadsheet file",
                        ),
                        containerShape = groupedItemShape(1, 2, outerRadius = 24.dp, innerRadius = 6.dp),
                        iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                        onClick = {
                            val prefix = if (lang.code == "en") "valry-transactions" else "valry-transaksi"
                            val fileName = "$prefix-${LocalDate.now()}.csv"
                            csvLauncher.launch(fileName)
                        },
                    )
                }
            }
        }

        item(key = "section_about") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SettingsSectionHeader(tr("Tentang", "About"))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val (updateSubtitle, updateBadge) = when (val state = updateState) {
                        AppUpdateUiState.Idle -> tr(
                            "Cek & pasang pembaruan langsung dari GitHub",
                            "Check & install updates directly from GitHub",
                        ) to null
                        AppUpdateUiState.Checking -> tr(
                            "Memeriksa pembaruan terbaru...",
                            "Checking for latest updates...",
                        ) to null
                        is AppUpdateUiState.UpToDate -> tr(
                            "Sudah versi terbaru (v${state.currentVersion})",
                            "Up to date (v${state.currentVersion})",
                        ) to null
                        is AppUpdateUiState.UpdateAvailable -> {
                            val size = AppVersionHelper.formatFileSize(state.release.apkSizeBytes)
                            tr(
                                "Versi baru ${state.release.tagName} tersedia ($size)",
                                "New version ${state.release.tagName} available ($size)",
                            ) to tr("Baru", "New")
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
                            tr(
                                "Mengunduh ${state.release.tagName}$pctText...",
                                "Downloading ${state.release.tagName}$pctText...",
                            ) to null
                        }
                        is AppUpdateUiState.ReadyToInstall -> tr(
                            "APK ${state.release.tagName} siap dipasang",
                            "APK ${state.release.tagName} ready to install",
                        ) to tr("Siap", "Ready")
                        is AppUpdateUiState.Error -> tr(
                            "Gagal memeriksa pembaruan · Ketuk untuk coba lagi",
                            "Update check failed · Tap to retry",
                        ) to null
                    }

                    SettingsActionRow(
                        icon = Icons.Rounded.SystemUpdate,
                        title = tr("Periksa Pembaruan", "Check for Updates"),
                        subtitle = updateSubtitle,
                        containerShape = groupedItemShape(0, 2, outerRadius = 24.dp, innerRadius = 6.dp),
                        iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = { onOpenAppUpdate(updateBounds.rect) },
                        modifier = Modifier.onGloballyPositioned { updateBounds.rect = it.boundsInRoot() },
                        trailingBadge = updateBadge,
                    )

                    SettingsActionRow(
                        icon = Icons.Rounded.Description,
                        title = tr("Catatan Rilis", "Release Notes"),
                        subtitle = "Valry v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) · Offline-first",
                        containerShape = groupedItemShape(1, 2, outerRadius = 24.dp, innerRadius = 6.dp),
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
    trailingContent: (@Composable () -> Unit)? = null,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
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
            if (trailingContent != null) {
                Box(modifier = Modifier.padding(end = 8.dp)) {
                    trailingContent()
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
internal fun AccentSeedPickerRow(
    selectedSeed: ValryAccentSeed,
    dynamicColorActive: Boolean,
    isDark: Boolean,
    onSelectSeed: (ValryAccentSeed) -> Unit,
) {
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val lang = ValryThemeTokens.language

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
                        contentDescription = lang.pick("Aksen ${seed.label}", "Accent ${seed.label}")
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
