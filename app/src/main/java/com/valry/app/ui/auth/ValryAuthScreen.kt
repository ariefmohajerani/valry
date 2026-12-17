package com.valry.app.ui.auth

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Language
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.valry.app.core.designsystem.component.FluidMorphSheet
import com.valry.app.core.designsystem.motion.BoundsHolder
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
            is GooglePickerOutcome.Success -> {
                viewModel.submitGoogleCredential(outcome.credential, preferencesController)
            }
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
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            val viewportHeight = maxHeight
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 440.dp)
                        .heightIn(min = viewportHeight)
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Quiet top-right language switcher
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val nextLang = if (lang == ValryLanguage.INDONESIAN) {
                            ValryLanguage.ENGLISH
                        } else {
                            ValryLanguage.INDONESIAN
                        }
                        val langDesc = if (lang == ValryLanguage.INDONESIAN) {
                            "Ganti bahasa ke English"
                        } else {
                            "Switch language to Bahasa Indonesia"
                        }
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .clip(CircleShape)
                                .tactilePress(withHaptic = true) {
                                    preferencesController.onSelectLanguage(nextLang)
                                }
                                .semantics {
                                    role = Role.Button
                                    contentDescription = langDesc
                                },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = lang.code.uppercase(),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    // Prominent centered Valry branding
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Surface(
                            modifier = Modifier.size(84.dp),
                            shape = MaterialShapes.Cookie9Sided.toShape(),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            ),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = "Valry",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(38.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = "Valry",
                            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        AnimatedContent(
                            targetState = uiState.mode,
                            transitionSpec = {
                                if (animationsEnabled) {
                                    fadeIn(MotionSpecs.TabEffectsSpring) togetherWith
                                        fadeOut(MotionSpecs.TabEffectsSpring)
                                } else {
                                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                }
                            },
                            label = "auth_mode_subtitle",
                        ) { mode ->
                            val subtitle = when (mode) {
                                AuthMode.LOGIN -> tr(
                                    "Catat keuangan harian dengan rapi dan tenang.",
                                    "Keep your daily money clear and organized.",
                                )
                                AuthMode.SIGN_UP -> tr(
                                    "Buat akun Valry baru dengan Gmail.",
                                    "Create a new Valry account with Gmail.",
                                )
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(max = 280.dp),
                            )
                        }
                    }

                    // Bottom minimalist action stack
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AnimatedVisibility(
                            visible = uiState.error != null,
                            enter = if (animationsEnabled) {
                                fadeIn(MotionSpecs.TabEffectsSpring) + expandVertically()
                            } else {
                                fadeIn(tween(0))
                            },
                            exit = if (animationsEnabled) {
                                fadeOut(MotionSpecs.TabEffectsSpring) + shrinkVertically()
                            } else {
                                fadeOut(tween(0))
                            },
                        ) {
                            val err = uiState.error
                            if (err != null) {
                                val isNetwork = err is AuthError.NetworkUnavailable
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
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 4.dp)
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
                                        if (err is AuthError.UnregisteredEmail && uiState.mode == AuthMode.LOGIN) {
                                            OutlinedButton(
                                                onClick = { viewModel.switchMode(AuthMode.SIGN_UP) },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 44.dp),
                                                shape = RoundedCornerShape(14.dp),
                                                border = BorderStroke(1.dp, valryColors.negative.copy(alpha = 0.55f)),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    contentColor = valryColors.negative,
                                                ),
                                            ) {
                                                Text(
                                                    text = tr("Daftar Sekarang", "Switch to Sign Up"),
                                                    style = MaterialTheme.typography.labelLarge,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = ::launchGooglePicker,
                            enabled = !uiState.isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp),
                            shape = RoundedCornerShape(28.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                                disabledContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                        ) {
                            if (uiState.isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = tr("Menghubungkan akun Google...", "Connecting Google account..."),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                )
                            } else {
                                Surface(
                                    modifier = Modifier.size(26.dp),
                                    shape = CircleShape,
                                    color = Color.White,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        GoogleMarkGlyph(modifier = Modifier.size(15.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                val ctaLabel = when (uiState.mode) {
                                    AuthMode.LOGIN -> tr("Masuk dengan Google", "Continue with Google")
                                    AuthMode.SIGN_UP -> tr("Daftar dengan Google", "Sign up with Google")
                                }
                                Text(
                                    text = ctaLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                        }

                        if (canContinueLocalOffline) {
                            TextButton(
                                onClick = { viewModel.continueLocalOffline() },
                                enabled = !uiState.isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp),
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            ) {
                                Text(
                                    text = tr(
                                        "Lanjutkan pakai catatan lokal (Offline)",
                                        "Continue with local ledger (Offline)",
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val prompt = when (uiState.mode) {
                                AuthMode.LOGIN -> tr("Belum punya akun?", "New to Valry?")
                                AuthMode.SIGN_UP -> tr("Sudah punya akun?", "Already have an account?")
                            }
                            val switchAction = when (uiState.mode) {
                                AuthMode.LOGIN -> tr("Daftar", "Sign up")
                                AuthMode.SIGN_UP -> tr("Masuk", "Log in")
                            }
                            val targetMode = if (uiState.mode == AuthMode.LOGIN) {
                                AuthMode.SIGN_UP
                            } else {
                                AuthMode.LOGIN
                            }
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(
                                onClick = { viewModel.switchMode(targetMode) },
                                enabled = !uiState.isLoading,
                                modifier = Modifier.heightIn(min = 44.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = switchAction,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        textDecoration = TextDecoration.Underline,
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            TextButton(
                                onClick = {
                                    legalOriginBounds = termsLinkBounds.rect
                                    activeLegalDoc = LegalDocumentType.TERMS_OF_USE
                                },
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .onGloballyPositioned { coords ->
                                        termsLinkBounds.rect = coords.boundsInRoot()
                                    },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = tr("Ketentuan Layanan", "Terms of Use"),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        textDecoration = TextDecoration.Underline,
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }

                            Text(
                                text = "·",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.CenterVertically),
                            )

                            TextButton(
                                onClick = {
                                    legalOriginBounds = privacyLinkBounds.rect
                                    activeLegalDoc = LegalDocumentType.PRIVACY_POLICY
                                },
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .onGloballyPositioned { coords ->
                                        privacyLinkBounds.rect = coords.boundsInRoot()
                                    },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = tr("Kebijakan Privasi", "Privacy Policy"),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        textDecoration = TextDecoration.Underline,
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }

        FluidMorphSheet(
            visible = activeLegalDoc != null,
            originBoundsInRoot = legalOriginBounds,
            originContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            sheetContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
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
private fun GoogleMarkGlyph(modifier: Modifier = Modifier) {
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

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
