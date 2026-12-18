package com.valry.app.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhonelinkErase
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.component.ExpressiveSegmentedControl
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.groupedItemShape
import com.valry.app.core.i18n.pick
import com.valry.app.core.i18n.tr
import com.valry.app.data.remote.GooglePickerOutcome
import com.valry.app.data.remote.GoogleSignInCredentialResult
import com.valry.app.data.remote.GoogleSignInHelper
import com.valry.app.data.remote.GuestDataMigrationChoice
import com.valry.app.data.remote.GuestLocalDataSummary
import com.valry.app.data.repository.AuthError
import com.valry.app.data.repository.AuthMode
import kotlinx.coroutines.launch

@Composable
internal fun rememberGooglePickerTrigger(
    isBusy: Boolean,
    onSetBusy: (Boolean) -> Unit,
    onCredentialSuccess: (GoogleSignInCredentialResult) -> Unit,
    onCancelled: () -> Unit,
    onFailed: (String) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val activity = remember(context) { context.findHostActivity() }
    val lang = ValryThemeTokens.language
    val scope = rememberCoroutineScope()

    val legacyGoogleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { activityResult ->
        when (val outcome = GoogleSignInHelper.parseLegacySignInResult(activityResult.data)) {
            is GooglePickerOutcome.Success -> onCredentialSuccess(outcome.credential)
            GooglePickerOutcome.Cancelled -> onCancelled()
            is GooglePickerOutcome.Failed -> onFailed(outcome.message)
            GooglePickerOutcome.NeedsLegacyIntent -> onFailed(
                lang.pick("Akun Google tidak merespons.", "Google account picker returned no credential."),
            )
        }
    }

    return {
        val hostActivity = activity
        if (hostActivity == null) {
            onFailed(lang.pick("Activity tidak tersedia", "Activity unavailable"))
        } else if (!isBusy) {
            onSetBusy(true)
            scope.launch {
                when (val outcome = GoogleSignInHelper.requestGoogleIdTokenViaCredentialManager(hostActivity)) {
                    is GooglePickerOutcome.Success -> onCredentialSuccess(outcome.credential)
                    GooglePickerOutcome.NeedsLegacyIntent -> {
                        val intent = runCatching { GoogleSignInHelper.buildLegacySignInIntent(hostActivity) }.getOrNull()
                        if (intent != null) {
                            legacyGoogleLauncher.launch(intent)
                        } else {
                            onFailed(
                                lang.pick(
                                    "Gagal membuka pemilih akun Google.",
                                    "Failed to open Google account chooser.",
                                ),
                            )
                        }
                    }
                    GooglePickerOutcome.Cancelled -> onCancelled()
                    is GooglePickerOutcome.Failed -> onFailed(outcome.message)
                }
            }
        }
    }
}

@Composable
internal fun AuthErrorBanner(
    error: AuthError,
    activeMode: AuthMode,
    onSwitchToSignUp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val valryColors = ValryThemeTokens.colors
    val isNetwork = error is AuthError.NetworkUnavailable
    val cardBg = if (isNetwork) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        valryColors.negativeContainer
    }
    val cardFg = if (isNetwork) {
        MaterialTheme.colorScheme.onSurface
    } else {
        valryColors.negative
    }
    val errorMessage = when (error) {
        is AuthError.UnregisteredEmail -> tr(
            "Email ${error.email} belum terdaftar dan belum tersedia. Harap Daftar Baru terlebih dahulu.",
            "Email ${error.email} is not registered yet. Please Sign Up first.",
        )
        is AuthError.NonGmailAccount -> tr(
            "Email ${error.email} bukan akun Gmail. Saat ini Valry mewajibkan akun @gmail.com.",
            "${error.email} is not a Gmail address. Valry currently requires a @gmail.com account.",
        )
        AuthError.NetworkUnavailable -> tr(
            "Internet diperlukan untuk verifikasi akun Google. Periksa koneksi lalu coba lagi.",
            "Internet connection is required for Google account verification. Please try again.",
        )
        AuthError.PermissionDeniedRulesMissing -> tr(
            "Akses Firestore ditolak. Pastikan firestore.rules sudah dipublish di Firebase Console.",
            "Firestore access denied. Please publish firestore.rules in Firebase Console.",
        )
        is AuthError.Generic -> error.message
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = if (isNetwork) Icons.Rounded.WifiOff else Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = cardFg,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(18.dp),
                )
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = cardFg,
                    modifier = Modifier.weight(1f),
                )
            }
            if (error is AuthError.UnregisteredEmail && activeMode == AuthMode.LOGIN) {
                OutlinedButton(
                    onClick = onSwitchToSignUp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, valryColors.negative.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = valryColors.negative,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = tr("Daftar Sekarang", "Switch to Sign Up"),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GuestModeIntroSheet(
    currentNickname: String,
    isLoading: Boolean,
    onConfirmStartGuest: (optionalNickname: String) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val valryColors = ValryThemeTokens.colors
    var nicknameDraft by remember(currentNickname) { mutableStateOf(currentNickname) }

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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier.size(46.dp),
                shape = MaterialShapes.Cookie6Sided.toShape(),
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("Mulai Mode Tamu", "Start Guest Mode"),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = tr(
                        "Coba catat keuangan harian langsung tanpa perlu login Gmail dulu.",
                        "Try daily tracking and analytics right away before signing in with Google.",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Local-only disclaimer surface (WCAG AA checked: warning 5.41:1 Light / 7.00:1 Dark, onSurface 14.64:1 Light / 9.48:1 Dark)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = valryColors.warningContainer,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhonelinkErase,
                    contentDescription = null,
                    tint = valryColors.warning,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(20.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = tr(
                            "Data hanya tersimpan lokal di HP ini",
                            "Data is stored locally on this phone only",
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = valryColors.warning,
                    )
                    Text(
                        text = tr(
                            "Jika kamu pindah HP, reset perangkat, atau menghapus aplikasi sebelum menghubungkan akun Google, seluruh catatan Mode Tamu tidak akan ikut terbawa.",
                            "If you switch phones, reset your device, or uninstall the app before linking a Google account, Guest Mode records will not transfer.",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudSync,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(20.dp),
                )
                Text(
                    text = tr(
                        "Nanti saat sudah cocok dan ingin login Google lewat Tab Me, kamu bisa memilih untuk membawa data lokal yang ada ke database Cloud.",
                        "Later, whenever you choose to connect Google in Tab Me, you can bring your existing local records into Cloud Firestore.",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        OutlinedTextField(
            value = nicknameDraft,
            onValueChange = { if (it.length <= 40) nicknameDraft = it },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading,
            label = { Text(tr("Nama panggilan (opsional)", "Display nickname (optional)")) },
            placeholder = { Text(tr("Tamu Valry", "Valry Guest")) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onCancel,
                enabled = !isLoading,
                modifier = Modifier
                    .weight(0.82f)
                    .heightIn(min = 50.dp),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            ) {
                Text(
                    text = tr("Batal", "Cancel"),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Button(
                onClick = { onConfirmStartGuest(nicknameDraft) },
                enabled = !isLoading,
                modifier = Modifier
                    .weight(1.38f)
                    .heightIn(min = 50.dp),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr("Menyiapkan...", "Starting..."),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        softWrap = false,
                    )
                } else {
                    Text(
                        text = tr("Masuk Mode Tamu", "Enter Guest Mode"),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GuestGoogleUpgradeSheet(
    summary: GuestLocalDataSummary,
    selectedMode: AuthMode,
    allowModeSwitch: Boolean,
    isLoading: Boolean,
    error: AuthError?,
    onModeChange: (AuthMode) -> Unit,
    onConnectGoogle: (effectiveMode: AuthMode, choice: GuestDataMigrationChoice) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = ValryThemeTokens.language
    var selectedChoice by remember(summary.hasAnyUserData) {
        mutableStateOf(
            if (summary.hasAnyUserData) {
                GuestDataMigrationChoice.CARRY_OVER_LOCAL_DATA
            } else {
                GuestDataMigrationChoice.USE_CLOUD_OR_START_CLEAN
            },
        )
    }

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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier.size(46.dp),
                shape = MaterialShapes.Cookie6Sided.toShape(),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.CloudSync,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (summary.hasAnyUserData) {
                        tr("Hubungkan Akun Google", "Connect Google Account")
                    } else if (selectedMode == AuthMode.SIGN_UP) {
                        tr("Daftar Akun Google", "Sign Up with Google")
                    } else {
                        tr("Masuk Akun Google", "Sign In with Google")
                    },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (summary.hasAnyUserData) {
                        tr(
                            "Pilih apakah catatan Mode Tamu saat ini ingin dibawa ke database Cloud.",
                            "Choose whether to bring your current local Guest records into Cloud Firestore.",
                        )
                    } else {
                        tr(
                            "Simpan dan sinkronkan seluruh buku kasmu secara otomatis ke Cloud Firestore.",
                            "Back up and sync your ledger automatically with Cloud Firestore.",
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (allowModeSwitch) {
            ExpressiveSegmentedControl(
                items = listOf(AuthMode.SIGN_UP, AuthMode.LOGIN),
                selectedItem = selectedMode,
                onItemSelected = { next -> if (!isLoading) onModeChange(next) },
                label = { mode ->
                    when (mode) {
                        AuthMode.SIGN_UP -> lang.pick("Daftar Baru", "Sign Up")
                        AuthMode.LOGIN -> lang.pick("Masuk Akun", "Log In")
                    }
                },
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (error != null) {
            AuthErrorBanner(
                error = error,
                activeMode = selectedMode,
                onSwitchToSignUp = { onModeChange(AuthMode.SIGN_UP) },
            )
        }

        if (summary.hasAnyUserData) {
            val detailParts = remember(summary, lang) {
                buildList {
                    if (summary.transactionCount > 0) {
                        add(lang.pick("${summary.transactionCount} transaksi", "${summary.transactionCount} transactions"))
                    }
                    if (summary.customOrModifiedWalletCount > 0) {
                        add(lang.pick("${summary.customOrModifiedWalletCount} dompet diatur", "${summary.customOrModifiedWalletCount} wallets updated"))
                    }
                    if (summary.customOrModifiedCategoryCount > 0) {
                        add(lang.pick("${summary.customOrModifiedCategoryCount} kategori", "${summary.customOrModifiedCategoryCount} custom categories"))
                    }
                    if (summary.planningItemCount > 0) {
                        add(lang.pick("${summary.planningItemCount} rencana", "${summary.planningItemCount} planning items"))
                    }
                }.joinToString(", ")
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storage,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = tr(
                            "Data lokal terdeteksi: $detailParts.",
                            "Local data detected: $detailParts.",
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                MigrationOptionCard(
                    title = tr("Bawa Data Lokal ke Database", "Carry Over Local Data to Cloud"),
                    subtitle = if (selectedMode == AuthMode.SIGN_UP) {
                        tr(
                            "Simpan semua transaksi, saldo dompet, kategori, dan perencanaan Mode Tamu ke akun barumu.",
                            "Save all local Guest transactions, wallet balances, categories, and plans to your new Cloud account.",
                        )
                    } else {
                        tr(
                            "Gabungkan catatan Mode Tamu dengan data yang sudah tersimpan di akun Googlemu tanpa menimpa riwayat Cloud.",
                            "Merge local Guest records with your existing Google Cloud data safely.",
                        )
                    },
                    icon = Icons.Rounded.CloudUpload,
                    selected = selectedChoice == GuestDataMigrationChoice.CARRY_OVER_LOCAL_DATA,
                    enabled = !isLoading,
                    shape = groupedItemShape(0, 2, outerRadius = 22.dp, innerRadius = 6.dp),
                    onClick = { selectedChoice = GuestDataMigrationChoice.CARRY_OVER_LOCAL_DATA },
                )

                MigrationOptionCard(
                    title = tr("Mulai Bersih Tanpa Data Tamu", "Start Clean Without Guest Data"),
                    subtitle = if (selectedMode == AuthMode.SIGN_UP) {
                        tr(
                            "Bersihkan catatan uji coba Mode Tamu setelah pendaftaran berhasil dan mulai buku kas baru.",
                            "Clear local Guest trial records after sign-up succeeds and start with a fresh ledger.",
                        )
                    } else {
                        tr(
                            "Bersihkan catatan Mode Tamu setelah login berhasil dan muat data yang tersimpan di akun Googlemu.",
                            "Clear local Guest records after login succeeds and load only your Google Cloud data.",
                        )
                    },
                    icon = Icons.Rounded.RestartAlt,
                    selected = selectedChoice == GuestDataMigrationChoice.USE_CLOUD_OR_START_CLEAN,
                    enabled = !isLoading,
                    shape = groupedItemShape(1, 2, outerRadius = 22.dp, innerRadius = 6.dp),
                    onClick = { selectedChoice = GuestDataMigrationChoice.USE_CLOUD_OR_START_CLEAN },
                )
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Text(
                    text = tr(
                        "Belum ada transaksi Mode Tamu di perangkat ini. Setelah terhubung, akun Gmailmu siap disinkronkan secara otomatis.",
                        "No local Guest records exist yet. Once connected, your Gmail account syncs automatically.",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Button(
                onClick = {
                    val effectiveChoice = if (summary.hasAnyUserData) {
                        selectedChoice
                    } else {
                        GuestDataMigrationChoice.USE_CLOUD_OR_START_CLEAN
                    }
                    onConnectGoogle(selectedMode, effectiveChoice)
                },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                    disabledContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = tr("Menghubungkan akun Google...", "Connecting Google account..."),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        softWrap = false,
                    )
                } else {
                    Surface(
                        modifier = Modifier.size(24.dp),
                        shape = CircleShape,
                        color = Color.White,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            GoogleMarkGlyph(modifier = Modifier.size(14.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    val ctaLabel = when (selectedMode) {
                        AuthMode.SIGN_UP -> tr("Daftar & Hubungkan Google", "Sign Up with Google")
                        AuthMode.LOGIN -> tr("Masuk dengan Google", "Continue with Google")
                    }
                    Text(
                        text = ctaLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }

            TextButton(
                onClick = onCancel,
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Text(
                    text = tr("Batal", "Cancel"),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun MigrationOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(shape)
            .then(
                if (enabled) {
                    Modifier.tactilePress(pressedScale = 0.985f, withHaptic = true, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            },
        shape = shape,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = if (selected) {
            BorderStroke(1.3.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        } else {
            null
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    ),
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            Icon(
                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline
                },
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp),
            )
        }
    }
}

@Composable
internal fun GoogleMarkGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokePx = size.minDimension * 0.22f
        val inset = strokePx / 2f
        val arcSize = Size(size.width - strokePx, size.height - strokePx)
        val topLeft = Offset(inset, inset)

        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -140f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Butt),
        )
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 140f,
            sweepAngle = 80f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Butt),
        )
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Butt),
        )
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -4f,
            sweepAngle = 52f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Butt),
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.52f, size.height * 0.50f),
            end = Offset(size.width * 0.94f, size.height * 0.50f),
            strokeWidth = strokePx,
            cap = StrokeCap.Butt,
        )
    }
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}
