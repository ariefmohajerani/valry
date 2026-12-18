package com.valry.app.ui.auth

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PhoneAndroid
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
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
import com.valry.app.core.i18n.tr
import com.valry.app.data.remote.GuestDataMigrationChoice
import com.valry.app.data.repository.AuthMode

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun ValryAuthScreen(
    viewModel: AuthViewModel,
    preferencesController: ValryPreferencesController,
    canContinueLocalOffline: Boolean,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.authUiState.collectAsStateWithLifecycle()
    val guestDataSummary by viewModel.guestDataSummary.collectAsStateWithLifecycle()
    val lang = ValryThemeTokens.language
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    var activeLegalDoc by remember { mutableStateOf<LegalDocumentType?>(null) }
    var lastLegalDoc by remember { mutableStateOf<LegalDocumentType?>(null) }
    if (activeLegalDoc != null) {
        lastLegalDoc = activeLegalDoc
    }
    var legalOriginBounds by remember { mutableStateOf<Rect?>(null) }
    val termsLinkBounds = remember { BoundsHolder() }
    val privacyLinkBounds = remember { BoundsHolder() }

    var showGuestIntroSheet by remember { mutableStateOf(false) }
    var showGoogleUpgradeSheet by remember { mutableStateOf(false) }
    var pendingMigrationChoice by remember {
        mutableStateOf(GuestDataMigrationChoice.CARRY_OVER_LOCAL_DATA)
    }
    var pendingGoogleMode by remember { mutableStateOf(AuthMode.LOGIN) }
    val googleButtonBounds = remember { BoundsHolder() }
    val guestButtonBounds = remember { BoundsHolder() }

    val triggerGooglePicker = rememberGooglePickerTrigger(
        isBusy = uiState.isLoading,
        onSetBusy = viewModel::setBusy,
        onCredentialSuccess = { credential ->
            viewModel.submitGoogleCredential(
                credential = credential,
                preferencesController = preferencesController,
                modeOverride = if (showGoogleUpgradeSheet) pendingGoogleMode else uiState.mode,
                migrationChoice = if (guestDataSummary.hasAnyUserData) {
                    pendingMigrationChoice
                } else {
                    GuestDataMigrationChoice.USE_CLOUD_OR_START_CLEAN
                },
                onSuccess = { showGoogleUpgradeSheet = false },
            )
        },
        onCancelled = viewModel::onGoogleSignInCancelled,
        onFailed = viewModel::onGoogleSignInFailed,
    )

    val hasExistingLocalGuestData = canContinueLocalOffline || guestDataSummary.hasAnyUserData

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
                            .padding(vertical = 24.dp),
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
                            visible = uiState.error != null && !showGoogleUpgradeSheet,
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
                                AuthErrorBanner(
                                    error = err,
                                    activeMode = uiState.mode,
                                    onSwitchToSignUp = { viewModel.switchMode(AuthMode.SIGN_UP) },
                                    modifier = Modifier.padding(bottom = 4.dp),
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (guestDataSummary.hasAnyUserData) {
                                    viewModel.clearError()
                                    pendingGoogleMode = uiState.mode
                                    showGoogleUpgradeSheet = true
                                } else {
                                    pendingMigrationChoice = GuestDataMigrationChoice.USE_CLOUD_OR_START_CLEAN
                                    triggerGooglePicker()
                                }
                            },
                            enabled = !uiState.isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .onGloballyPositioned { coords ->
                                    googleButtonBounds.rect = coords.boundsInRoot()
                                },
                            shape = RoundedCornerShape(28.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                                disabledContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                        ) {
                            if (uiState.isLoading && !showGoogleUpgradeSheet) {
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
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                if (hasExistingLocalGuestData) {
                                    viewModel.continueLocalOffline()
                                } else {
                                    viewModel.clearError()
                                    showGuestIntroSheet = true
                                }
                            },
                            enabled = !uiState.isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .onGloballyPositioned { coords ->
                                    guestButtonBounds.rect = coords.boundsInRoot()
                                },
                            shape = RoundedCornerShape(25.dp),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhoneAndroid,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (hasExistingLocalGuestData) {
                                    tr("Lanjutkan Mode Tamu", "Continue in Guest Mode")
                                } else {
                                    tr("Masuk sebagai Tamu", "Continue as Guest")
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                maxLines = 1,
                                softWrap = false,
                            )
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
            visible = showGuestIntroSheet,
            originBoundsInRoot = guestButtonBounds.rect,
            originContainerColor = MaterialTheme.colorScheme.surface,
            sheetContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            originCornerRadius = 25.dp,
            onDismissRequest = {
                if (!uiState.isLoading) {
                    showGuestIntroSheet = false
                }
            },
        ) {
            GuestModeIntroSheet(
                currentNickname = preferencesController.preferences.displayName,
                isLoading = uiState.isLoading,
                onConfirmStartGuest = { nickname ->
                    viewModel.startGuestSession(nickname, preferencesController)
                    showGuestIntroSheet = false
                },
                onCancel = { showGuestIntroSheet = false },
            )
        }

        FluidMorphSheet(
            visible = showGoogleUpgradeSheet,
            originBoundsInRoot = googleButtonBounds.rect,
            originContainerColor = MaterialTheme.colorScheme.primary,
            sheetContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            originCornerRadius = 28.dp,
            onDismissRequest = {
                if (!uiState.isLoading) {
                    showGoogleUpgradeSheet = false
                }
            },
        ) {
            GuestGoogleUpgradeSheet(
                summary = guestDataSummary,
                selectedMode = pendingGoogleMode,
                allowModeSwitch = true,
                isLoading = uiState.isLoading,
                error = uiState.error,
                onModeChange = { nextMode ->
                    pendingGoogleMode = nextMode
                    viewModel.switchMode(nextMode)
                },
                onConnectGoogle = { effectiveMode, choice ->
                    pendingGoogleMode = effectiveMode
                    pendingMigrationChoice = choice
                    triggerGooglePicker()
                },
                onCancel = { showGoogleUpgradeSheet = false },
            )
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

