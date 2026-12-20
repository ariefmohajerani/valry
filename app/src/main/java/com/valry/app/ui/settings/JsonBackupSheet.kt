package com.valry.app.ui.settings

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.SaveAs
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.i18n.pick
import com.valry.app.core.i18n.tr
import com.valry.app.data.local.AutoBackupPreferences
import com.valry.app.domain.backup.AutoBackupFrequency
import com.valry.app.domain.backup.AutoBackupSettings
import com.valry.app.domain.backup.JsonRestoreMode
import com.valry.app.domain.backup.ValryBackupSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val MAX_BACKUP_BYTES = 15 * 1024 * 1024

@Composable
fun JsonBackupSheet(
    backupState: JsonBackupUiState,
    localSummary: ValryBackupSummary,
    autoBackupSettings: AutoBackupSettings,
    isRunningAutoBackup: Boolean,
    isSignedInToCloud: Boolean,
    onExportBackupJson: suspend () -> String,
    onExportTransactionsCsv: suspend () -> String,
    onBackupFileLoaded: (rawJson: String, fileName: String) -> Unit,
    onBackupFileError: (String) -> Unit,
    onConfirmRestore: (JsonRestoreMode) -> Unit,
    onToggleAutoBackup: (Boolean) -> Unit,
    onSelectAutoBackupFrequency: (AutoBackupFrequency) -> Unit,
    onAutoBackupFolderPicked: (Uri) -> Unit,
    onRunAutoBackupNow: () -> Unit,
    onResetState: () -> Unit,
    onShowMessage: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val lang = ValryThemeTokens.language
    var selectedRestoreMode by remember(backupState) { mutableStateOf(JsonRestoreMode.MERGE) }
    var isExporting by remember { mutableStateOf(false) }
    var isExportingCsv by remember { mutableStateOf(false) }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            onAutoBackupFolderPicked(uri)
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isExportingCsv = true
                val ok = try {
                    val csv = onExportTransactionsCsv()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(csv.toByteArray(Charsets.UTF_8))
                        } ?: error("OutputStream null")
                    }
                    true
                } catch (_: Throwable) {
                    false
                } finally {
                    isExportingCsv = false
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

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isExporting = true
                val ok = try {
                    val json = onExportBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("OutputStream null")
                    }
                    true
                } catch (_: Throwable) {
                    false
                } finally {
                    isExporting = false
                }
                onShowMessage(
                    if (ok) {
                        lang.pick("Backup JSON berhasil disimpan", "JSON backup saved")
                    } else {
                        lang.pick("Gagal menyimpan berkas backup JSON", "Failed to save JSON backup file")
                    },
                )
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val readResult = withContext(Dispatchers.IO) {
                    readTextWithLimit(context, uri, MAX_BACKUP_BYTES)
                }
                readResult.onSuccess { (fileName, text) ->
                    onBackupFileLoaded(text, fileName)
                }.onFailure { err ->
                    onBackupFileError(
                        err.message ?: lang.pick(
                            "Gagal membaca berkas backup yang dipilih.",
                            "Unable to read the selected backup file.",
                        ),
                    )
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SaveAs,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(9.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("Backup & Ekspor Data", "Backup & Export Data"),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = tr(
                        "Cadangan JSON lengkap, Auto-Backup & ekspor CSV",
                        "Full JSON backup, Auto-Backup & CSV export",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Unencrypted local backup warning banner.
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = valryColors.warningContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = valryColors.warning,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(20.dp),
                )
                Text(
                    text = tr(
                        "Berkas backup JSON tidak terenkripsi dan berisi seluruh catatan keuanganmu. Simpan di tempat yang aman.",
                        "JSON backup files are not encrypted and contain your full financial ledger. Store them in a safe place.",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        when (backupState) {
            JsonBackupUiState.Idle -> {
                SummaryCard(
                    title = tr("Data Lokal Saat Ini", "Current Local Data"),
                    summary = localSummary,
                    numericLabelStyle = numericType.labelMetric,
                )

                Button(
                    onClick = {
                        val fileName = "valry-backup-${LocalDate.now()}.json"
                        exportLauncher.launch(fileName)
                    },
                    enabled = !isExporting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("Menyimpan Backup...", "Saving Backup..."), style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("Ekspor Backup JSON", "Export JSON Backup"), style = MaterialTheme.typography.labelLarge)
                    }
                }

                OutlinedButton(
                    onClick = {
                        importLauncher.launch(
                            arrayOf("application/json", "text/plain", "application/octet-stream", "*/*"),
                        )
                    },
                    enabled = !isExporting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.UploadFile,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr("Pilih Berkas JSON untuk Pulihkan", "Choose JSON File to Restore"),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                OutlinedButton(
                    onClick = {
                        val prefix = if (lang.code == "en") "valry-transactions" else "valry-transaksi"
                        val fileName = "$prefix-${LocalDate.now()}.csv"
                        csvExportLauncher.launch(fileName)
                    },
                    enabled = !isExporting && !isExportingCsv,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    if (isExportingCsv) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("Menyimpan CSV...", "Saving CSV..."), style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.FileDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr("Ekspor Transaksi ke CSV", "Export Transactions to CSV"),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                AutoBackupCard(
                    settings = autoBackupSettings,
                    isRunning = isRunningAutoBackup,
                    lang = lang,
                    onToggleEnabled = { enable ->
                        if (enable && !autoBackupSettings.hasFolder) {
                            folderPickerLauncher.launch(null)
                        } else {
                            onToggleAutoBackup(enable)
                        }
                    },
                    onSelectFrequency = onSelectAutoBackupFrequency,
                    onPickFolder = { folderPickerLauncher.launch(null) },
                    onRunNow = onRunAutoBackupNow,
                )

                TextButton(
                    onClick = onClose,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                ) {
                    Text(tr("Tutup", "Close"), style = MaterialTheme.typography.labelLarge)
                }
            }

            JsonBackupUiState.Working -> {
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
                        Text(
                            text = tr("Memproses berkas backup...", "Processing backup file..."),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            is JsonBackupUiState.PreviewReady -> {
                val exportedText = remember(backupState.summary.exportedAtMillis, lang) {
                    formatExportedTimestamp(backupState.summary.exportedAtMillis, lang)
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = backupState.fileName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (exportedText != null || backupState.summary.appVersion.isNotBlank()) {
                            val meta = buildList {
                                if (exportedText != null) add(exportedText)
                                if (backupState.summary.appVersion.isNotBlank()) {
                                    add("Valry v${backupState.summary.appVersion}")
                                }
                            }.joinToString(" · ")
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        BackupCountsRow(backupState.summary, numericType.labelMetric)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = tr("Metode pemulihan", "Restore mode"),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    RestoreModeOptionCard(
                        selected = selectedRestoreMode == JsonRestoreMode.MERGE,
                        title = tr("Gabungkan dengan data saat ini", "Merge with current data"),
                        subtitle = tr(
                            "Menjaga data lama tetap aman dan menggabungkan kategori/dompet yang sama.",
                            "Keeps existing entries and matches identical categories and wallets.",
                        ),
                        onClick = { selectedRestoreMode = JsonRestoreMode.MERGE },
                    )

                    RestoreModeOptionCard(
                        selected = selectedRestoreMode == JsonRestoreMode.REPLACE,
                        title = tr("Ganti semua data lokal", "Replace all local data"),
                        subtitle = if (isSignedInToCloud) {
                            tr(
                                "Mengosongkan data saat ini lalu menggantinya dengan isi backup (ikut tersinkron ke Cloud).",
                                "Clears current data and replaces it with the backup (syncs to Cloud).",
                            )
                        } else {
                            tr(
                                "Mengosongkan seluruh data di perangkat lalu menggantinya dengan isi backup.",
                                "Clears all records on this device and replaces them with the backup.",
                            )
                        },
                        isDestructive = true,
                        onClick = { selectedRestoreMode = JsonRestoreMode.REPLACE },
                    )
                }

                Button(
                    onClick = { onConfirmRestore(selectedRestoreMode) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedRestoreMode == JsonRestoreMode.REPLACE) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        contentColor = if (selectedRestoreMode == JsonRestoreMode.REPLACE) {
                            MaterialTheme.colorScheme.onError
                        } else {
                            MaterialTheme.colorScheme.onPrimary
                        },
                    ),
                ) {
                    Text(
                        text = if (selectedRestoreMode == JsonRestoreMode.REPLACE) {
                            tr("Ganti Data dengan Backup", "Replace Data with Backup")
                        } else {
                            tr("Gabungkan Backup Sekarang", "Merge Backup Now")
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                TextButton(
                    onClick = onResetState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                ) {
                    Text(tr("Pilih Berkas Lain", "Choose Another File"), style = MaterialTheme.typography.labelLarge)
                }
            }

            is JsonBackupUiState.Completed -> {
                val res = backupState.result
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
                                text = tr("Data berhasil dipulihkan", "Data restored"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = valryColors.positive,
                            )
                            Text(
                                text = tr(
                                    "${res.transactionsCount} transaksi · ${res.walletsCount} dompet · ${res.categoriesCount} kategori diproses (${if (res.mode == JsonRestoreMode.MERGE) "gabung" else "ganti semua"}).",
                                    "${res.transactionsCount} transactions · ${res.walletsCount} wallets · ${res.categoriesCount} categories processed (${if (res.mode == JsonRestoreMode.MERGE) "merged" else "replaced"}).",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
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

            is JsonBackupUiState.Error -> {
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
                                text = tr("Gagal memproses backup", "Backup error"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Text(
                                text = backupState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }

                Button(
                    onClick = onResetState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Text(tr("Kembali", "Back"), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(
    title: String,
    summary: ValryBackupSummary,
    numericLabelStyle: androidx.compose.ui.text.TextStyle,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            BackupCountsRow(summary, numericLabelStyle)
        }
    }
}

@Composable
private fun BackupCountsRow(
    summary: ValryBackupSummary,
    numericLabelStyle: androidx.compose.ui.text.TextStyle,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "${summary.transactionsCount} ${tr("transaksi", "transactions")}",
                style = numericLabelStyle,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "${summary.walletsCount} ${tr("dompet", "wallets")}",
                style = numericLabelStyle,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "${summary.categoriesCount} ${tr("kategori", "categories")}",
                style = numericLabelStyle,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "${summary.budgetsCount} ${tr("anggaran", "budgets")}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${summary.billsCount} ${tr("tagihan", "bills")}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${summary.goalsCount} ${tr("tujuan", "goals")}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RestoreModeOptionCard(
    selected: Boolean,
    title: String,
    subtitle: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit,
) {
    val activeColor = if (isDestructive) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) {
            if (isDestructive) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            }
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = if (selected) BorderStroke(1.5.dp, activeColor) else null,
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                this.role = Role.RadioButton
                this.selected = selected
            }
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RadioButton(
                selected = selected,
                onClick = null,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (selected && isDestructive) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else if (selected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected && isDestructive) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else if (selected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

@Composable
private fun AutoBackupCard(
    settings: AutoBackupSettings,
    isRunning: Boolean,
    lang: ValryLanguage,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectFrequency: (AutoBackupFrequency) -> Unit,
    onPickFolder: () -> Unit,
    onRunNow: () -> Unit,
) {
    val valryColors = ValryThemeTokens.colors
    val lastRunText = remember(settings.lastBackupAtMillis, lang) {
        formatExportedTimestamp(settings.lastBackupAtMillis, lang)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Auto-Backup Lokal", "Local Auto-Backup"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = tr(
                            "Simpan otomatis maks. 2 file (latest & prev) di folder pilihanmu.",
                            "Keep up to 2 rolling files (latest & prev) in your chosen folder.",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = settings.enabled,
                    onCheckedChange = onToggleEnabled,
                )
            }

            if (settings.hasFolder || settings.enabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FrequencyOptionChip(
                        label = tr("Harian", "Daily"),
                        selected = settings.frequency == AutoBackupFrequency.DAILY,
                        onClick = { onSelectFrequency(AutoBackupFrequency.DAILY) },
                        modifier = Modifier.weight(1f),
                    )
                    FrequencyOptionChip(
                        label = tr("Mingguan", "Weekly"),
                        selected = settings.frequency == AutoBackupFrequency.WEEKLY,
                        onClick = { onSelectFrequency(AutoBackupFrequency.WEEKLY) },
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onPickFolder,
                        enabled = !isRunning,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (settings.hasFolder) {
                                tr("Ganti Folder", "Change Folder")
                            } else {
                                tr("Pilih Folder", "Choose Folder")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
                    }

                    Button(
                        onClick = onRunNow,
                        enabled = settings.hasFolder && !isRunning,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        if (isRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tr("Backup Kini", "Back Up Now"),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                            )
                        }
                    }
                }

                if (settings.folderDisplayName.isNotBlank()) {
                    Text(
                        text = tr(
                            "Folder: ${settings.folderDisplayName}",
                            "Folder: ${settings.folderDisplayName}",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (settings.lastBackupStatus == AutoBackupPreferences.STATUS_ERROR && settings.lastBackupError.isNotBlank()) {
                    Text(
                        text = settings.lastBackupError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                } else if (lastRunText != null) {
                    Text(
                        text = tr(
                            "Backup terakhir: $lastRunText",
                            "Last backup: $lastRunText",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = valryColors.positive,
                    )
                }
            }
        }
    }
}

@Composable
private fun FrequencyOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = modifier
            .height(40.dp)
            .semantics {
                this.role = Role.RadioButton
                this.selected = selected
            }
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (selected) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

private fun formatExportedTimestamp(millis: Long, lang: ValryLanguage): String? {
    if (millis <= 0L) return null
    val locale = if (lang == ValryLanguage.ENGLISH) Locale.US else Locale.forLanguageTag("id-ID")
    val formatter = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", locale)
    return runCatching {
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(formatter)
    }.getOrNull()
}

private fun readTextWithLimit(
    context: Context,
    uri: Uri,
    maxBytes: Int,
): Result<Pair<String, String>> = runCatching {
    val fileName = resolveDisplayName(context, uri)
    val content = context.contentResolver.openInputStream(uri)?.use { input ->
        val buffer = ByteArray(16 * 1024)
        val out = ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                throw IllegalArgumentException("Ukuran berkas terlalu besar untuk backup JSON Valry.")
            }
            out.write(buffer, 0, read)
        }
        out.toString(Charsets.UTF_8.name())
    } ?: throw IllegalArgumentException("Tidak dapat membuka berkas yang dipilih.")
    fileName to content
}

private fun resolveDisplayName(context: Context, uri: Uri): String {
    return runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else {
                null
            }
        }
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: "valry-backup.json"
}
