package com.valry.app.ui.onboarding

import android.animation.ValueAnimator
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.valry.app.core.designsystem.component.ExpressiveSegmentedControl
import com.valry.app.core.designsystem.component.NativeAmountInputCard
import com.valry.app.core.designsystem.component.UserProfileAvatar
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryPreferencesController
import com.valry.app.core.designsystem.theme.ValryThemeMode
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.walletExpressiveShape
import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.i18n.localizedLabel
import com.valry.app.core.i18n.localizedName
import com.valry.app.core.i18n.pick
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.data.repository.AuthenticatedUserProfile
import com.valry.app.ui.auth.AuthViewModel
import com.valry.app.ui.navigation.LiquidGlassDockPreviewCard
import com.valry.app.ui.settings.AccentSeedPickerRow
import com.valry.app.ui.wallet.WalletViewModel
import kotlinx.coroutines.launch

@Composable
fun ValryOnboardingScreen(
    profile: AuthenticatedUserProfile?,
    isLocalOfflineGuest: Boolean = profile == null,
    authViewModel: AuthViewModel,
    walletViewModel: WalletViewModel,
    preferencesController: ValryPreferencesController,
    modifier: Modifier = Modifier,
) {
    val lang = ValryThemeTokens.language
    val prefs = preferencesController.preferences
    val valryColors = ValryThemeTokens.colors
    val walletState by walletViewModel.uiState.collectAsStateWithLifecycle()
    val authUiState by authViewModel.authUiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })
    val progressTarget = (pagerState.currentPage + 1) / 4f
    val progressAnimated by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = MotionSpecs.gentleSpring(),
        label = "onboarding_step_progress",
    )

    var nicknameDraft by remember(profile?.uid, isLocalOfflineGuest) {
        mutableStateOf(
            profile?.displayName?.ifBlank { profile.googleDefaultNickname }
                ?: prefs.displayName,
        )
    }
    val walletBalances = remember { mutableStateMapOf<Long, Long>() }
    var editingWalletId by remember { mutableStateOf<Long?>(null) }
    var monthlyBudgetDraft by remember { mutableLongStateOf(0L) }

    val systemDark = isSystemInDarkTheme()
    val isDark = when (prefs.themeMode) {
        ValryThemeMode.SYSTEM -> systemDark
        ValryThemeMode.LIGHT -> false
        ValryThemeMode.DARK -> true
    }

    fun finishSetup(budgetOverride: Long? = monthlyBudgetDraft.takeIf { it > 0L }) {
        authViewModel.completeOnboarding(
            displayName = nicknameDraft,
            walletInitialBalances = walletBalances.toMap(),
            monthlyBudgetLimit = budgetOverride,
            preferencesController = preferencesController,
        )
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
                .widthIn(max = 520.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            // Top bar with Back button, step counter, and skip/finish shortcut
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (pagerState.currentPage > 0) {
                    IconButton(
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage - 1)
                            }
                        },
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = tr("Kembali", "Back"),
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(44.dp))
                }

                Text(
                    text = tr(
                        "Langkah ${pagerState.currentPage + 1} dari 4",
                        "Step ${pagerState.currentPage + 1} of 4",
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                TextButton(
                    onClick = { finishSetup(budgetOverride = null) },
                    enabled = !authUiState.isLoading,
                    modifier = Modifier.heightIn(min = 44.dp),
                ) {
                    Text(tr("Lewati", "Skip"))
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { if (animationsEnabled) progressAnimated else progressTarget },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(100.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )

            Spacer(modifier = Modifier.height(16.dp))

            HorizontalPager(
                state = pagerState,
                userScrollEnabled = false,
                modifier = Modifier.weight(1f),
            ) { page ->
                when (page) {
                    0 -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            UserProfileAvatar(
                                photoUrl = profile?.photoUrl.orEmpty(),
                                displayName = nicknameDraft.ifBlank {
                                    if (isLocalOfflineGuest) {
                                        tr("Tamu Valry", "Valry Guest")
                                    } else {
                                        profile?.googleDefaultNickname.orEmpty()
                                    }
                                },
                                size = 72.dp,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr("Selamat datang di Valry", "Welcome to Valry"),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (profile != null && !isLocalOfflineGuest) {
                                        profile.email
                                    } else {
                                        tr(
                                            "Mode Tamu · Tersimpan lokal di perangkat ini",
                                            "Guest Mode · Stored locally on this device",
                                        )
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        OutlinedTextField(
                            value = nicknameDraft,
                            onValueChange = { if (it.length <= 40) nicknameDraft = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(tr("Nama panggilan (sapaan Beranda & Tab Me)", "Display nickname (Home & Me tab)")) },
                            placeholder = {
                                Text(
                                    if (profile != null && !isLocalOfflineGuest) {
                                        profile.googleDefaultNickname.ifBlank { tr("Nama kamu", "Your name") }
                                    } else {
                                        tr("Tamu Valry", "Valry Guest")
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

                        ExpressiveSegmentedControl(
                            items = ValryLanguage.entries,
                            selectedItem = prefs.language,
                            onItemSelected = preferencesController.onSelectLanguage,
                            label = { it.nativeLabel },
                        )

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = tr("Kenali cara kerja Valry", "How Valry helps you daily"),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                OnboardingFeatureRow(
                                    icon = Icons.Rounded.Insights,
                                    title = tr("Beranda & Analitik Real-Time", "Live Home & Analytics"),
                                    subtitle = tr(
                                        "Pantau pengeluaran, tren harian, dan donat kategori dalam satu layar.",
                                        "Track daily spending curves and category shares in one calm view.",
                                    ),
                                )
                                OnboardingFeatureRow(
                                    icon = Icons.Rounded.AccountBalanceWallet,
                                    title = tr("Multi-Dompet & Perencanaan", "Multi-Wallets & Planning"),
                                    subtitle = tr(
                                        "Pisahkan saldo Tunai, Bank, E-Wallet, serta target anggaran dan tabungan.",
                                        "Organize Cash, Bank, E-Wallet balances alongside monthly budgets and goals.",
                                    ),
                                )
                                if (isLocalOfflineGuest) {
                                    OnboardingFeatureRow(
                                        icon = Icons.Rounded.PhoneAndroid,
                                        title = tr("100% Lokal & Privat di HP", "100% Local & Private on Device"),
                                        subtitle = tr(
                                            "Semua catatan tersimpan offline di perangkat ini, bisa backup JSON atau hubungkan Google kapan saja di Tab Me.",
                                            "All entries stay offline on this device, with JSON backup or Google sync available anytime in Tab Me.",
                                        ),
                                    )
                                } else {
                                    OnboardingFeatureRow(
                                        icon = Icons.Rounded.CloudSync,
                                        title = tr("Offline Cache + Cloud Firestore", "Offline Cache + Cloud Firestore"),
                                        subtitle = tr(
                                            "Semua transaksi tersimpan di HP dan tersinkron otomatis ke akun Googlemu.",
                                            "Every entry saves locally first and syncs automatically to your Google cloud space.",
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    1 -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = tr("Atur Tema & Tampilan Awal", "Choose Your Look & Theme"),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = tr(
                                    "Ubah tema terang, gelap, atau ikuti sistem dan lihat hasilnya langsung sekarang.",
                                    "Pick Light, Dark, or System mode with your favorite accent color and preview it live.",
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Brightness6, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = tr("Mode Tema", "Theme Mode"),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                ExpressiveSegmentedControl(
                                    items = ValryThemeMode.entries,
                                    selectedItem = prefs.themeMode,
                                    onItemSelected = preferencesController.onSelectThemeMode,
                                    label = { it.localizedLabel(lang) },
                                )

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = tr("Warna Aksen", "Accent Color"),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                AccentSeedPickerRow(
                                    selectedSeed = prefs.accentSeed,
                                    dynamicColorActive = prefs.dynamicColorEnabled,
                                    isDark = isDark,
                                    onSelectSeed = { seed ->
                                        preferencesController.onToggleDynamicColor(false)
                                        preferencesController.onSelectAccentSeed(seed)
                                    },
                                )

                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = tr("Ikuti warna wallpaper (Material You)", "Match wallpaper (Material You)"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Switch(
                                            checked = prefs.dynamicColorEnabled,
                                            onCheckedChange = preferencesController.onToggleDynamicColor,
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = tr("Efek Liquid Glass Dock", "Liquid Glass Dock Optics"),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                LiquidGlassDockPreviewCard(
                                    glassIntensity = prefs.glassIntensity,
                                )
                                val glassPresets = listOf(
                                    "Frosted" to 0.22f,
                                    tr("Seimbang", "Balanced") to 0.52f,
                                    "Crystal" to 0.84f,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    glassPresets.forEach { (presetName, presetValue) ->
                                        val isActive = prefs.glassIntensity in (presetValue - 0.14f)..(presetValue + 0.16f)
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 46.dp)
                                                .tactilePress(withHaptic = true) {
                                                    preferencesController.onUpdateGlassIntensity(presetValue)
                                                }
                                                .semantics {
                                                    role = Role.RadioButton
                                                    selected = isActive
                                                    contentDescription = "Preset Liquid Glass $presetName"
                                                },
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isActive) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainer
                                            },
                                            border = if (isActive) {
                                                BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                                            } else {
                                                null
                                            },
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = presetName,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (isActive) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = tr(
                                        "Pilih tingkat kebeningan dan ketuk preview dock untuk merasakan transisi kapsulnya.",
                                        "Switch presets and tap preview dock tabs to compare translucency and refraction.",
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    2 -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = tr("Saldo Awal & Privasi", "Starting Balances & Privacy"),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = tr(
                                    "Opsional: isi saldo awal dompetmu sekarang atau atur nanti di Tab Dompet.",
                                    "Optional: set your opening wallet balances now or adjust them anytime in Wallets.",
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        walletState.walletSummaries.forEach { summary ->
                            val wallet = summary.wallet
                            val value = walletBalances[wallet.id] ?: wallet.initialBalance
                            val isSelected = editingWalletId == wallet.id
                            val token = CategoryCatalog.colorFor(wallet.colorKey)
                            val icon = CategoryCatalog.iconFor(wallet.iconKey)
                            val corner by animateDpAsState(
                                targetValue = if (isSelected) 24.dp else 18.dp,
                                animationSpec = MotionSpecs.ShapeMorphSpring,
                                label = "onboarding_wallet_corner",
                            )
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(if (animationsEnabled) corner else 18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .tactilePress(withHaptic = true) {
                                                editingWalletId = if (isSelected) null else wallet.id
                                            },
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Surface(
                                            shape = walletExpressiveShape(wallet.id, wallet.name),
                                            color = token.container(valryColors.isDark),
                                            modifier = Modifier.size(38.dp),
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = token.accent(valryColors.isDark),
                                                modifier = Modifier.padding(8.dp),
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = wallet.localizedName(lang),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = CurrencyFormatter.formatRupiah(value),
                                            style = ValryThemeTokens.numeric.titleMetric,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    if (isSelected) {
                                        NativeAmountInputCard(
                                            amount = value,
                                            onAmountChange = { next -> walletBalances[wallet.id] = next },
                                            label = wallet.localizedName(lang),
                                            amountColor = MaterialTheme.colorScheme.onSurface,
                                            autoFocusOnAppear = true,
                                            imeAction = ImeAction.Done,
                                            showQuickIncrements = true,
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VisibilityOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tr("Sembunyikan saldo otomatis saat buka", "Auto-hide balances on launch"),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = tr(
                                            "Cocok saat membuka aplikasi di tempat umum.",
                                            "Mask amounts automatically until you tap the eye icon.",
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = prefs.autoHideOnLaunch,
                                    onCheckedChange = { enabled ->
                                        preferencesController.onToggleAutoHideOnLaunch(enabled)
                                        if (enabled) {
                                            preferencesController.onToggleHideWalletBalance(true)
                                        }
                                    },
                                )
                            }
                        }
                    }

                    else -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = tr("Target Anggaran Bulanan", "Monthly Budget Target"),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = tr(
                                    "Opsional: tentukan batas belanja bulan ini supaya Valry otomatis memberi sinyal progresnya.",
                                    "Optional: pick a monthly spending cap so Valry can track your budget progress.",
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        val budgetPresets = listOf(
                            2_000_000L to "Rp 2 jt",
                            3_500_000L to "Rp 3,5 jt",
                            5_000_000L to "Rp 5 jt",
                            10_000_000L to "Rp 10 jt",
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            budgetPresets.forEach { (presetVal, labelText) ->
                                val active = monthlyBudgetDraft == presetVal
                                val chipBg by animateColorAsState(
                                    targetValue = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                    animationSpec = MotionSpecs.gentleSpring(),
                                    label = "budget_preset_bg",
                                )
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 46.dp)
                                        .tactilePress(withHaptic = true) {
                                            monthlyBudgetDraft = if (active) 0L else presetVal
                                        },
                                    shape = RoundedCornerShape(14.dp),
                                    color = chipBg,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = labelText,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (active) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        NativeAmountInputCard(
                            amount = monthlyBudgetDraft,
                            onAmountChange = { monthlyBudgetDraft = it },
                            label = tr("Batas pengeluaran bulan ini", "Monthly spending budget"),
                            amountColor = if (monthlyBudgetDraft > 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            autoFocusOnAppear = false,
                            imeAction = ImeAction.Done,
                            showQuickIncrements = false,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (pagerState.currentPage < 3) {
                Button(
                    onClick = {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(22.dp),
                ) {
                    Text(
                        text = tr("Lanjut", "Continue"),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { finishSetup(budgetOverride = null) },
                        enabled = !authUiState.isLoading,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                        shape = RoundedCornerShape(22.dp),
                    ) {
                        Text(tr("Nanti Saja", "Skip Budget"), style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = { finishSetup() },
                        enabled = !authUiState.isLoading,
                        modifier = Modifier
                            .weight(1.4f)
                            .height(54.dp),
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        if (authUiState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text(
                                text = tr("Mulai Gunakan Valry", "Start Using Valry"),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingFeatureRow(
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
        Column(modifier = Modifier.weight(1f)) {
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
