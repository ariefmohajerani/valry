package com.valry.app.ui.auth

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.valry.app.core.designsystem.motion.BoundsHolder
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.valry.app.core.designsystem.component.FluidMorphSheet
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryPreferencesController
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.i18n.pick
import com.valry.app.core.i18n.tr
import com.valry.app.data.remote.GooglePickerOutcome
import com.valry.app.data.remote.GoogleSignInHelper
import com.valry.app.data.repository.AuthError
import com.valry.app.data.repository.AuthMode
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun ValryAuthScreen(
    viewModel: AuthViewModel,
    preferencesController: ValryPreferencesController,
    canContinueLocalOffline: Boolean,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.authUiState.collectAsStateWithLifecycle()
    val lang = ValryThemeTokens.language
    val valryColors = ValryThemeTokens.colors
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    var activeLegalDoc by remember { mutableStateOf<LegalDocumentType?>(null) }
    var lastLegalDoc by remember { mutableStateOf<LegalDocumentType?>(null) }
    if (activeLegalDoc != null) {
        lastLegalDoc = activeLegalDoc
    }
    var legalOriginBounds by remember { mutableStateOf<Rect?>(null) }
    val termsLinkBounds = remember { BoundsHolder() }
    val privacyLinkBounds = remember { BoundsHolder() }

    val legacyGoogleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { activityResult ->
        when (val outcome = GoogleSignInHelper.parseLegacySignInResult(activityResult.data)) {
            is GooglePickerOutcome.Success -> viewModel.submitGoogleCredential(outcome.credential, preferencesController)
            is GooglePickerOutcome.Cancelled -> viewModel.onGoogleSignInCancelled()
            is GooglePickerOutcome.Failed -> viewModel.onGoogleSignInFailed(outcome.message)
            GooglePickerOutcome.NeedsLegacyIntent -> viewModel.onGoogleSignInFailed(
                lang.pick("Akun Google tidak merespons.", "Google account picker returned no credential."),
            )
        }
    }

    fun launchGooglePicker() {
        val hostActivity = activity
        if (hostActivity == null) {
            viewModel.onGoogleSignInFailed(lang.pick("Activity tidak tersedia", "Activity unavailable"))
            return
        }
        if (uiState.isLoading) return
        viewModel.setBusy(true)
        scope.launch {
            when (val outcome = GoogleSignInHelper.requestGoogleIdTokenViaCredentialManager(hostActivity)) {
                is GooglePickerOutcome.Success -> {
                    viewModel.submitGoogleCredential(outcome.credential, preferencesController)
                }
                GooglePickerOutcome.NeedsLegacyIntent -> {
                    val intent = runCatching { GoogleSignInHelper.buildLegacySignInIntent(hostActivity) }.getOrNull()
                    if (intent != null) {
                        legacyGoogleLauncher.launch(intent)
                    } else {
                        viewModel.onGoogleSignInFailed(
                            lang.pick("Gagal membuka pemilih akun Google.", "Failed to open Google account chooser."),
                        )
                    }
                }
                GooglePickerOutcome.Cancelled -> viewModel.onGoogleSignInCancelled()
                is GooglePickerOutcome.Failed -> viewModel.onGoogleSignInFailed(outcome.message)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: brand mark & live ID/EN language pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(MaterialShapes.Cookie9Sided.toShape())
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        text = "Valry",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                val nextLang = if (lang == ValryLanguage.INDONESIAN) ValryLanguage.ENGLISH else ValryLanguage.INDONESIAN
                Surface(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .tactilePress(withHaptic = true) {
                            preferencesController.onSelectLanguage(nextLang)
                        }
                        .semantics {
                            role = Role.Button
                            contentDescription = lang.pick("Ganti bahasa ke English", "Switch language to Indonesian")
                        },
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (lang == ValryLanguage.INDONESIAN) "ID · EN" else "EN · ID",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Main center card
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                AnimatedContent(
                    targetState = uiState.mode,
                    transitionSpec = {
                        (fadeIn(MotionSpecs.gentleSpring()) + expandVertically())
                            .togetherWith(fadeOut() + shrinkVertically())
                    },
                    label = "auth_mode_header",
                ) { mode ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = when (mode) {
                                AuthMode.LOGIN -> tr("Masuk ke Valry", "Sign in to Valry")
                                AuthMode.SIGN_UP -> tr("Daftar akun Valry", "Create Valry account")
                            },
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = when (mode) {
                                AuthMode.LOGIN -> tr(
                                    "Masuk dengan akun Gmail terdaftar untuk membuka catatan keuanganmu dan menyinkronkan data dari Cloud.",
                                    "Sign in with your registered Gmail account to open your ledger and sync across sessions.",
                                )
                                AuthMode.SIGN_UP -> tr(
                                    "Daftar sekali memakai Gmail agar profil, dompet, transaksi, dan anggaran aman tersimpan lokal dan di Firebase Cloud.",
                                    "Register once with Gmail to keep your profile, wallets, transactions, and budgets safely backed up to Cloud Firestore.",
                                )
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Concrete capability hints
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AuthInfoRow(
                            icon = Icons.Rounded.MarkEmailRead,
                            title = tr("Wajib akun Gmail (@gmail.com)", "Gmail account required (@gmail.com)"),
                            subtitle = tr(
                                "Foto profil Google dan nama panggilan otomatis siap dipakai di Beranda & Tab Me.",
                                "Your Google avatar and first nickname automatically appear on Home & Tab Me.",
                            ),
                        )
                        AuthInfoRow(
                            icon = Icons.Rounded.CloudDone,
                            title = tr("Lancar saat offline, auto-sync saat online", "Works offline, auto-syncs online"),
                            subtitle = tr(
                                "Transaksi tetap bisa dicatat tanpa internet di database lokal lalu diunggah otomatis saat sinyal kembali.",
                                "Entries are cached locally offline in Room and synced automatically to Firebase when online.",
                            ),
                        )
                    }
                }

                // Error alert banner (accessible + polite live region)
                AnimatedVisibility(
                    visible = uiState.error != null,
                    enter = if (animationsEnabled) fadeIn() + expandVertically() else fadeIn(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    uiState.error?.let { err ->
                        val isNetwork = err is AuthError.NetworkUnavailable
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { liveRegion = LiveRegionMode.Polite },
                            shape = RoundedCornerShape(20.dp),
                            color = valryColors.negativeContainer,
                            border = BorderStroke(1.dp, valryColors.negative.copy(alpha = 0.35f)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isNetwork) Icons.Rounded.WifiOff else Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = valryColors.negative,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(20.dp),
                                    )
                                    val errorMessage = when (err) {
                                        is AuthError.UnregisteredEmail -> tr(
                                            "Email ${err.email} belum terdaftar dan belum tersedia. Harap Sign Up terlebih dahulu.",
                                            "Email ${err.email} is not registered yet. Please Sign Up first.",
                                        )
                                        is AuthError.NonGmailAccount -> tr(
                                            "Email ${err.email} bukan akun Gmail. Saat ini Valry mewajibkan akun @gmail.com.",
                                            "${err.email} is not a Gmail address. Valry currently requires a @gmail.com account.",
                                        )
                                        AuthError.NetworkUnavailable -> tr(
                                            "Internet diperlukan untuk verifikasi akun Google. Periksa koneksi lalu coba lagi.",
                                            "Internet connection is required for Google account verification. Please try again.",
                                        )
                                        AuthError.PermissionDeniedRulesMissing -> tr(
                                            "Akses Firestore ditolak. Pastikan firestore.rules sudah dipublish di Firebase Console.",
                                            "Firestore access denied. Please publish firestore.rules in Firebase Console.",
                                        )
                                        is AuthError.Generic -> err.message
                                    }
                                    Text(
                                        text = errorMessage,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = valryColors.negative,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (err is AuthError.UnregisteredEmail && uiState.mode == AuthMode.LOGIN) {
                                    OutlinedButton(
                                        onClick = { viewModel.switchMode(AuthMode.SIGN_UP) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 44.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, valryColors.negative.copy(alpha = 0.5f)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = valryColors.negative,
                                        ),
                                    ) {
                                        Text(
                                            text = tr("Daftar Sekarang (Sign Up)", "Switch to Sign Up"),
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Primary Google CTA button
                Button(
                    onClick = ::launchGooglePicker,
                    enabled = !uiState.isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.2.dp,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = tr("Memproses akun Google...", "Connecting Google account..."),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center,
                        ) {
                            GoogleMarkGlyph(modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = when (uiState.mode) {
                                AuthMode.LOGIN -> tr("Masuk dengan Google", "Login with Google")
                                AuthMode.SIGN_UP -> tr("Daftar dengan Google", "Sign Up with Google")
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }

                if (canContinueLocalOffline) {
                    TextButton(
                        onClick = viewModel::continueLocalOffline,
                        enabled = !uiState.isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp),
                    ) {
                        Text(
                            text = tr(
                                "Lanjut menggunakan catatan lokal (Offline)",
                                "Continue with local ledger (Offline)",
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Footer matching Screenshot 3 + Term of Use & Privacy Policy sheets
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = if (uiState.mode == AuthMode.LOGIN) {
                            tr("Belum punya akun?", "Don't have an account?")
                        } else {
                            tr("Sudah punya akun?", "Already have an account?")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !uiState.isLoading) {
                                val next = if (uiState.mode == AuthMode.LOGIN) AuthMode.SIGN_UP else AuthMode.LOGIN
                                viewModel.switchMode(next)
                            }
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                            .semantics { role = Role.Button },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (uiState.mode == AuthMode.LOGIN) {
                                tr("Daftar", "Sign Up")
                            } else {
                                tr("Masuk", "Log In")
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = tr("Dengan melanjutkan kamu menyetujui ", "By continuing you agree to "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                    Box(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .onGloballyPositioned { termsLinkBounds.rect = it.boundsInRoot() }
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                legalOriginBounds = termsLinkBounds.rect
                                activeLegalDoc = LegalDocumentType.TERMS_OF_USE
                            }
                            .padding(horizontal = 4.dp, vertical = 12.dp)
                            .semantics { role = Role.Button },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = tr("Terms of Use", "Terms of Use"),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = TextDecoration.Underline,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = tr(" dan ", " and "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                    Box(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .onGloballyPositioned { privacyLinkBounds.rect = it.boundsInRoot() }
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                legalOriginBounds = privacyLinkBounds.rect
                                activeLegalDoc = LegalDocumentType.PRIVACY_POLICY
                            }
                            .padding(horizontal = 4.dp, vertical = 12.dp)
                            .semantics { role = Role.Button },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = tr("Privacy Policy", "Privacy Policy"),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = TextDecoration.Underline,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        FluidMorphSheet(
            visible = activeLegalDoc != null,
            originBoundsInRoot = legalOriginBounds,
            originContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            sheetContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            originCornerRadius = 16.dp,
            onDismissRequest = { activeLegalDoc = null },
        ) {
            lastLegalDoc?.let { doc ->
                LegalDocumentSheet(
                    documentType = doc,
                    onClose = { activeLegalDoc = null },
                )
            }
        }
    }
}

@Composable
private fun AuthInfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(34.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(7.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GoogleMarkGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokePx = size.minDimension * 0.22f
        val inset = strokePx / 2f
        val arcSize = Size(size.width - strokePx, size.height - strokePx)
        val topLeft = Offset(inset, inset)

        // Four Google emblem arcs drawn crisp in vector Canvas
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

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
