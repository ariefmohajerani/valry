package com.valry.app.ui.wallet

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.component.CompactFieldSelectorCard
import com.valry.app.core.designsystem.component.ExpressiveSegmentedControl
import com.valry.app.core.designsystem.component.InsufficientBalanceBanner
import com.valry.app.core.designsystem.component.NativeAmountInputCard
import com.valry.app.core.designsystem.component.PrivacyAnimatedText
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.walletExpressiveShape
import com.valry.app.core.i18n.localizedName
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.model.Wallet
import com.valry.app.domain.model.WalletSummary
import com.valry.app.domain.wallet.SavedTransferFeePreference
import com.valry.app.domain.wallet.TransferAdminFeeResolver
import com.valry.app.domain.wallet.TransferFeeMode
import com.valry.app.domain.wallet.WalletBalanceCheck
import com.valry.app.domain.wallet.WalletBalanceValidator
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletTransferSheet(
    wallets: List<Wallet>,
    initialFromWallet: Wallet?,
    walletSummaries: List<WalletSummary> = emptyList(),
    savedTransferFees: Map<String, SavedTransferFeePreference> = emptyMap(),
    initialToWalletId: Long? = null,
    initialAmount: Long = 0L,
    initialAdminFee: Long? = null,
    initialFeeMode: TransferFeeMode? = null,
    initialNote: String = "",
    hideBalance: Boolean = false,
    glassIntensity: Float = 0.72f,
    onConfirmTransfer: (
        fromWallet: Wallet,
        toWallet: Wallet,
        amount: Long,
        adminFee: Long,
        feeMode: TransferFeeMode,
        rememberFeePreference: Boolean,
        note: String,
        epochDay: Long,
    ) -> Unit,
) {
    if (wallets.size < 2) return
    val lang = ValryThemeTokens.language
    val valryColors = ValryThemeTokens.colors
    val isDark = valryColors.isDark
    val numericType = ValryThemeTokens.numeric
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val sheetHazeState = rememberHazeState()

    val defaultFrom = initialFromWallet?.id ?: wallets.first().id
    val defaultTo = initialToWalletId
        ?.takeIf { candidate -> candidate != defaultFrom && wallets.any { it.id == candidate } }
        ?: wallets.first { it.id != defaultFrom }.id

    val initialFrom = wallets.firstOrNull { it.id == defaultFrom } ?: wallets.first()
    val initialTo = wallets.firstOrNull { it.id == defaultTo } ?: wallets.first { it.id != initialFrom.id }
    val initialSuggestion = remember(initialFrom, initialTo, savedTransferFees) {
        TransferAdminFeeResolver.suggest(initialFrom, initialTo, savedTransferFees)
    }

    var fromId by remember(wallets, defaultFrom) { mutableLongStateOf(defaultFrom) }
    var toId by remember(wallets, defaultFrom, defaultTo) { mutableLongStateOf(defaultTo) }
    var amount by remember(initialAmount) { mutableLongStateOf(initialAmount.coerceAtLeast(0L)) }
    var adminFee by remember(wallets, defaultFrom, defaultTo, initialAdminFee) {
        mutableLongStateOf((initialAdminFee ?: initialSuggestion.fee).coerceAtLeast(0L))
    }
    var feeMode by remember(wallets, defaultFrom, defaultTo, initialFeeMode) {
        mutableStateOf(initialFeeMode ?: initialSuggestion.mode)
    }
    var userEditedFeeOrMode by remember(wallets, defaultFrom, defaultTo, initialAdminFee, initialFeeMode) {
        mutableStateOf(false)
    }
    var note by remember(initialNote) { mutableStateOf(initialNote) }
    var epochDay by remember { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var swapRotationTurns by remember { mutableIntStateOf(0) }

    val fromWallet = wallets.firstOrNull { it.id == fromId } ?: wallets.first()
    val toWallet = wallets.firstOrNull { it.id == toId } ?: wallets.first { it.id != fromWallet.id }
    val currentSuggestion = remember(fromWallet, toWallet, savedTransferFees) {
        TransferAdminFeeResolver.suggest(fromWallet, toWallet, savedTransferFees)
    }

    LaunchedEffect(savedTransferFees) {
        if (!userEditedFeeOrMode && initialAdminFee == null) {
            val suggestion = TransferAdminFeeResolver.suggest(fromWallet, toWallet, savedTransferFees)
            adminFee = suggestion.fee
            if (initialFeeMode == null) {
                feeMode = suggestion.mode
            }
        }
    }

    fun applySuggestionForPair(nextFromId: Long, nextToId: Long) {
        val nextFrom = wallets.firstOrNull { it.id == nextFromId } ?: return
        val nextTo = wallets.firstOrNull { it.id == nextToId } ?: return
        val suggestion = TransferAdminFeeResolver.suggest(nextFrom, nextTo, savedTransferFees)
        adminFee = suggestion.fee
        feeMode = suggestion.mode
        userEditedFeeOrMode = false
    }

    val fromSummary = walletSummaries.firstOrNull { it.wallet.id == fromWallet.id }
    val toSummary = walletSummaries.firstOrNull { it.wallet.id == toWallet.id }
    val breakdown = TransferAdminFeeResolver.calculateBreakdown(amount, adminFee, feeMode)
    val balanceCheck = WalletBalanceValidator.validateTransfer(
        fromWalletSummary = fromSummary,
        toWalletId = toWallet.id,
        amount = breakdown.outflowAmount,
    )
    val isFeeTooLarge = amount > 0L && adminFee > 0L && !breakdown.isValid
    val canConfirm = fromWallet.id != toWallet.id &&
        breakdown.isValid &&
        balanceCheck is WalletBalanceCheck.Valid

    val formattedFeeText = if (adminFee > 0L) CurrencyFormatter.formatGroupedNumber(adminFee) else ""
    val feeFieldValue = TextFieldValue(
        text = formattedFeeText,
        selection = TextRange(formattedFeeText.length),
    )

    val addedModeLabel = tr("Di luar nominal", "Added to sender")
    val deductedModeLabel = tr("Potong nominal", "Deducted")
    val swapRotation by animateFloatAsState(
        targetValue = 180f * swapRotationTurns,
        animationSpec = MotionSpecs.gentleSpring(),
        label = "transfer_swap_rotation",
    )

    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .hazeSource(state = sheetHazeState)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = tr("Transfer Antar Dompet", "Transfer Between Wallets"),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TransferRouteWalletCard(
                        label = tr("Dari", "From"),
                        wallet = fromWallet,
                        balance = fromSummary?.currentBalance ?: fromWallet.initialBalance,
                        hideBalance = hideBalance,
                        isDark = isDark,
                        animationsEnabled = animationsEnabled,
                        modifier = Modifier.weight(1f),
                    )
                    TransferRouteWalletCard(
                        label = tr("Ke", "To"),
                        wallet = toWallet,
                        balance = toSummary?.currentBalance ?: toWallet.initialBalance,
                        hideBalance = hideBalance,
                        isDark = isDark,
                        animationsEnabled = animationsEnabled,
                        modifier = Modifier.weight(1f),
                    )
                }

                val swapDesc = tr("Tukar dompet asal dan tujuan", "Swap source and destination wallets")
                Surface(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(44.dp)
                        .tactilePress(withHaptic = true) {
                            val nextFromId = toId
                            val nextToId = fromId
                            fromId = nextFromId
                            toId = nextToId
                            swapRotationTurns += 1
                            applySuggestionForPair(nextFromId, nextToId)
                        }
                        .semantics {
                            role = Role.Button
                            contentDescription = swapDesc
                        },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shadowElevation = 3.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    rotationZ = if (animationsEnabled) swapRotation else 0f
                                },
                        )
                    }
                }
            }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = tr("Dari Dompet", "From Wallet"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (fromSummary != null) {
                    Text(
                        text = tr(
                            "Saldo: ${CurrencyFormatter.formatRupiah(fromSummary.currentBalance)}",
                            "Balance: ${CurrencyFormatter.formatRupiah(fromSummary.currentBalance)}",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) {
                items(wallets, key = { "from_${it.id}" }) { wallet ->
                    TransferWalletChip(
                        wallet = wallet,
                        selected = wallet.id == fromWallet.id,
                        onClick = {
                            val nextFromId = wallet.id
                            val nextToId = if (toId == nextFromId) {
                                wallets.first { it.id != nextFromId }.id
                            } else {
                                toId
                            }
                            fromId = nextFromId
                            toId = nextToId
                            applySuggestionForPair(nextFromId, nextToId)
                        },
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = tr("Ke Dompet", "To Wallet"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) {
                items(wallets.filter { it.id != fromWallet.id }, key = { "to_${it.id}" }) { wallet ->
                    TransferWalletChip(
                        wallet = wallet,
                        selected = wallet.id == toWallet.id,
                        onClick = {
                            toId = wallet.id
                            applySuggestionForPair(fromId, wallet.id)
                        },
                    )
                }
            }
        }

        NativeAmountInputCard(
            amount = amount,
            onAmountChange = { amount = it },
            label = tr("Nominal Transfer", "Transfer Amount"),
            amountColor = when {
                balanceCheck is WalletBalanceCheck.InsufficientBalance ->
                    MaterialTheme.colorScheme.error
                amount > 0L -> MaterialTheme.colorScheme.onSurface
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            autoFocusOnAppear = false,
            showQuickIncrements = true,
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = tr("Biaya Admin", "Admin Fee"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    val badgeText = when {
                        userEditedFeeOrMode -> tr("Diedit", "Edited")
                        currentSuggestion.isRemembered -> tr("Diingat", "Remembered")
                        currentSuggestion.isAutoDetected -> tr("Otomatis", "Auto")
                        else -> null
                    }
                    if (badgeText != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (userEditedFeeOrMode) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                        ) {
                            Text(
                                text = badgeText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (userEditedFeeOrMode) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = feeFieldValue,
                    onValueChange = { next ->
                        adminFee = CurrencyFormatter.parseDigitsToAmount(next.text)
                            .coerceAtMost(TransferAdminFeeResolver.MAX_ADMIN_FEE)
                        userEditedFeeOrMode = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    prefix = {
                        Text(
                            text = "Rp ",
                            style = numericType.labelMetric,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    placeholder = {
                        Text(
                            text = tr("0 (Gratis)", "0 (Free)"),
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingIcon = if (adminFee > 0L) {
                        {
                            IconButton(
                                onClick = {
                                    adminFee = 0L
                                    userEditedFeeOrMode = true
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = tr("Atur gratis", "Set free"),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    } else {
                        null
                    },
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        fontFeatureSettings = "tnum",
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp),
                ) {
                    items(TransferAdminFeeResolver.QUICK_FEE_PRESETS, key = { it }) { preset ->
                        val isSelected = adminFee == preset
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .tactilePress(withHaptic = true) {
                                    adminFee = preset
                                    userEditedFeeOrMode = true
                                }
                                .semantics {
                                    role = Role.RadioButton
                                    selected = isSelected
                                },
                            shape = RoundedCornerShape(if (isSelected) 20.dp else 14.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                        ) {
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (preset == 0L) {
                                        tr("Gratis", "Free")
                                    } else {
                                        CurrencyFormatter.formatRupiah(preset)
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = adminFee > 0L,
                    enter = expandVertically(MotionSpecs.gentleSpring()) + fadeIn(MotionSpecs.gentleSpring()),
                    exit = shrinkVertically(MotionSpecs.gentleSpring()) + fadeOut(MotionSpecs.gentleSpring()),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExpressiveSegmentedControl(
                            items = listOf(TransferFeeMode.ADD_TO_OUTFLOW, TransferFeeMode.DEDUCT_FROM_INFLOW),
                            selectedItem = feeMode,
                            onItemSelected = { mode ->
                                feeMode = mode
                                userEditedFeeOrMode = true
                            },
                            label = { mode ->
                                when (mode) {
                                    TransferFeeMode.ADD_TO_OUTFLOW -> addedModeLabel
                                    TransferFeeMode.DEDUCT_FROM_INFLOW -> deductedModeLabel
                                }
                            },
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        when {
                            isFeeTooLarge -> {
                                Text(
                                    text = tr(
                                        "Biaya admin harus lebih kecil dari nominal transfer.",
                                        "Admin fee must be smaller than the transfer amount.",
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                            amount > 0L -> {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = tr(
                                                    "Keluar dari ${fromWallet.localizedName(lang)}",
                                                    "From ${fromWallet.localizedName(lang)}",
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Text(
                                                text = CurrencyFormatter.formatRupiah(
                                                    amount = breakdown.outflowAmount,
                                                    type = TransactionType.EXPENSE,
                                                ),
                                                style = numericType.labelMetric,
                                                color = valryColors.negative,
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = tr(
                                                    "Masuk ke ${toWallet.localizedName(lang)}",
                                                    "To ${toWallet.localizedName(lang)}",
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Text(
                                                text = CurrencyFormatter.formatRupiah(
                                                    amount = breakdown.inflowAmount,
                                                    type = TransactionType.INCOME,
                                                    includePlusForIncome = true,
                                                ),
                                                style = numericType.labelMetric,
                                                color = valryColors.positive,
                                            )
                                        }
                                    }
                                }
                            }
                            else -> {
                                Text(
                                    text = if (feeMode == TransferFeeMode.ADD_TO_OUTFLOW) {
                                        tr(
                                            "Biaya admin ditambahkan ke potongan dompet asal.",
                                            "Admin fee is added to the sender wallet debit.",
                                        )
                                    } else {
                                        tr(
                                            "Biaya admin dipotong langsung dari nominal yang masuk.",
                                            "Admin fee is deducted from the received amount.",
                                        )
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        CompactFieldSelectorCard(
            caption = tr("Tanggal Transfer", "Transfer Date"),
            value = DateRangeHelper.formatDateChipLabel(epochDay, language = lang),
            icon = Icons.Rounded.CalendarToday,
            iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
            badgeShape = RoundedCornerShape(12.dp),
            onClick = { showDatePicker = true },
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = note,
            onValueChange = { if (it.length <= 60) note = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(tr("Catatan transfer (opsional)", "Transfer note (optional)")) },
            placeholder = { Text(tr("Misal: Top up e-wallet", "e.g. Top up e-wallet")) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        )

        InsufficientBalanceBanner(
            check = balanceCheck,
        )
    }

        LiquidGlassSheetSaveButton(
            text = tr("Transfer Dana", "Transfer Funds"),
            enabled = canConfirm,
            hazeState = sheetHazeState,
            glassIntensity = glassIntensity,
            onClick = {
                if (canConfirm) {
                    onConfirmTransfer(
                        fromWallet,
                        toWallet,
                        amount,
                        breakdown.adminFee,
                        feeMode,
                        userEditedFeeOrMode,
                        note,
                        epochDay,
                    )
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.dp, vertical = 14.dp),
        )
    }

    if (showDatePicker) {
        val initialMillis = LocalDate.ofEpochDay(epochDay)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            epochDay = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toEpochDay()
                        }
                        showDatePicker = false
                    },
                ) {
                    Text(tr("Pilih", "Select"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(tr("Batal", "Cancel")) }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun TransferRouteWalletCard(
    label: String,
    wallet: Wallet,
    balance: Long,
    hideBalance: Boolean,
    isDark: Boolean,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val lang = ValryThemeTokens.language
    val numericType = ValryThemeTokens.numeric
    val palette = resolveWalletCardSurface(wallet.colorKey, isDark)
    val animatedBg by animateColorAsState(
        targetValue = palette.background,
        animationSpec = MotionSpecs.gentleSpring(),
        label = "transfer_route_bg",
    )
    val iconOption = CategoryCatalog.walletIcons.firstOrNull { it.key == wallet.iconKey }
        ?: CategoryCatalog.walletIcons.first()
    val badgeShape = walletExpressiveShape(
        walletId = wallet.id,
        fallbackSeed = wallet.name.ifBlank { wallet.iconKey },
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = if (animationsEnabled) animatedBg else palette.background,
        border = BorderStroke(1.dp, palette.borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(badgeShape)
                        .background(palette.badgeContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = iconOption.icon,
                        contentDescription = null,
                        tint = palette.content,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.mutedContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Text(
                text = wallet.localizedName(lang),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            PrivacyAnimatedText(
                visibleText = CurrencyFormatter.formatCompactRupiah(balance),
                hiddenText = "Rp \u2022\u2022\u2022\u2022",
                isHidden = hideBalance,
                style = numericType.labelMetric,
                color = palette.mutedContent,
            )
        }
    }
}

@Composable
private fun TransferWalletChip(
    wallet: Wallet,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val lang = ValryThemeTokens.language
    val isDark = ValryThemeTokens.colors.isDark
    val palette = resolveWalletCardSurface(wallet.colorKey, isDark)
    val iconOption = CategoryCatalog.walletIcons.firstOrNull { it.key == wallet.iconKey }
        ?: CategoryCatalog.walletIcons.first()
    val badgeShape = walletExpressiveShape(
        walletId = wallet.id,
        fallbackSeed = wallet.name.ifBlank { wallet.iconKey },
    )
    Surface(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .tactilePress(withHaptic = true, onClick = onClick)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            },
        shape = RoundedCornerShape(if (selected) 22.dp else 14.dp),
        color = if (selected) {
            palette.background
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 44.dp)
                .padding(start = 8.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(badgeShape)
                    .background(if (selected) palette.badgeContainer else palette.background),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = iconOption.icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = wallet.localizedName(lang),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) {
                    palette.content
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
