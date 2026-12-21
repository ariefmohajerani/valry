package com.valry.app.ui.security

import android.animation.ValueAnimator
import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.valry.app.R
import com.valry.app.core.designsystem.component.ExpressiveSegmentedControl
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.i18n.pick
import com.valry.app.core.i18n.tr
import com.valry.app.domain.security.APP_LOCK_PIN_LENGTH
import com.valry.app.domain.security.AppLockCrypto
import com.valry.app.domain.security.AppLockSettings
import com.valry.app.domain.security.AppLockTimeout
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun pinExpressiveShape(shapeIndex: Int): Shape {
    val polygon = when (shapeIndex.mod(8)) {
        0 -> MaterialShapes.Cookie9Sided
        1 -> MaterialShapes.SoftBurst
        2 -> MaterialShapes.Cookie6Sided
        3 -> MaterialShapes.Clover4Leaf
        4 -> MaterialShapes.Cookie4Sided
        5 -> MaterialShapes.Sunny
        6 -> MaterialShapes.Puffy
        else -> MaterialShapes.Flower
    }
    return polygon.toShape()
}

@Composable
fun ExpressivePinIndicatorRow(
    enteredLength: Int,
    slotShapeIndices: List<Int>,
    isError: Boolean,
    shakeTrigger: Int,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger == 0 || !animationsEnabled) return@LaunchedEffect
        val offsets = listOf(-22f, 20f, -15f, 12f, -6f, 0f)
        for (target in offsets) {
            shakeOffset.animateTo(
                targetValue = target,
                animationSpec = tween(durationMillis = 42),
            )
        }
    }

    val errorColor = MaterialTheme.colorScheme.error
    val filledColor = if (isError) errorColor else MaterialTheme.colorScheme.primary
    val emptyColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Row(
        modifier = modifier
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(APP_LOCK_PIN_LENGTH) { index ->
            val filled = index < enteredLength
            val shapeIndex = slotShapeIndices.getOrElse(index) { index }
            val shape = pinExpressiveShape(shapeIndex)

            val animatedScale by animateFloatAsState(
                targetValue = if (filled) 1f else 0.56f,
                animationSpec = spring(
                    dampingRatio = 0.58f,
                    stiffness = 520f,
                ),
                label = "pin_slot_scale_$index",
            )
            val animatedRotation by animateFloatAsState(
                targetValue = if (filled) 0f else -24f,
                animationSpec = spring(
                    dampingRatio = 0.65f,
                    stiffness = 460f,
                ),
                label = "pin_slot_rotation_$index",
            )
            val animatedColor by animateColorAsState(
                targetValue = if (filled) filledColor else emptyColor,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = 520f,
                ),
                label = "pin_slot_color_$index",
            )

            Box(
                modifier = Modifier.size(28.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer {
                            val s = if (animationsEnabled) animatedScale else if (filled) 1f else 0.56f
                            scaleX = s
                            scaleY = s
                            rotationZ = if (animationsEnabled) animatedRotation else 0f
                        }
                        .clip(if (filled) shape else CircleShape)
                        .background(if (animationsEnabled) animatedColor else if (filled) filledColor else emptyColor),
                )
            }
        }
    }
}

@Composable
fun ExpressivePinPad(
    onDigit: (Int) -> Unit,
    onBackspace: () -> Unit,
    showBiometricButton: Boolean,
    onBiometricClick: () -> Unit,
    enabled: Boolean,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val rows = listOf(
        listOf(1, 2, 3),
        listOf(4, 5, 6),
        listOf(7, 8, 9),
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        rows.forEach { rowDigits ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                rowDigits.forEach { digit ->
                    PinDigitKey(
                        digit = digit,
                        enabled = enabled,
                        animationsEnabled = animationsEnabled,
                        onClick = { onDigit(digit) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showBiometricButton) {
                PinIconActionKey(
                    icon = Icons.Rounded.Fingerprint,
                    contentDescription = tr("Buka dengan biometrik", "Unlock with biometrics"),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    enabled = enabled,
                    animationsEnabled = animationsEnabled,
                    onClick = onBiometricClick,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            PinDigitKey(
                digit = 0,
                enabled = enabled,
                animationsEnabled = animationsEnabled,
                onClick = { onDigit(0) },
                modifier = Modifier.weight(1f),
            )

            PinIconActionKey(
                icon = Icons.AutoMirrored.Rounded.Backspace,
                contentDescription = tr("Hapus angka", "Delete digit"),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                enabled = enabled,
                animationsEnabled = animationsEnabled,
                onClick = onBackspace,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PinDigitKey(
    digit: Int,
    enabled: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val cornerRadius by animateDpAsState(
        targetValue = if (pressed) 20.dp else 36.dp,
        animationSpec = MotionSpecs.ShapeMorphSpring,
        label = "pin_key_corner_$digit",
    )
    val containerColor by animateColorAsState(
        targetValue = if (pressed) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = MotionSpecs.gentleSpring(),
        label = "pin_key_bg_$digit",
    )
    val contentColor by animateColorAsState(
        targetValue = if (pressed) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = MotionSpecs.gentleSpring(),
        label = "pin_key_fg_$digit",
    )

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(if (animationsEnabled) cornerRadius else 36.dp),
        color = if (animationsEnabled) containerColor else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (animationsEnabled) contentColor else MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .heightIn(min = 68.dp)
            .height(72.dp)
            .semantics {
                role = Role.Button
                contentDescription = digit.toString()
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = digit.toString(),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 26.sp,
                    fontFeatureSettings = "tnum",
                ),
            )
        }
    }
}

@Composable
private fun PinIconActionKey(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    enabled: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val cornerRadius by animateDpAsState(
        targetValue = if (pressed) 20.dp else 36.dp,
        animationSpec = MotionSpecs.ShapeMorphSpring,
        label = "pin_action_key_corner",
    )

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(if (animationsEnabled) cornerRadius else 36.dp),
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier
            .heightIn(min = 68.dp)
            .height(72.dp)
            .semantics {
                role = Role.Button
                this.contentDescription = contentDescription
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
fun AppLockOverlay(
    settings: AppLockSettings,
    onVerifyPin: (String) -> Boolean,
    onUnlocked: () -> Unit,
    onRequestBiometric: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lang = ValryThemeTokens.language
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    var pinInput by remember { mutableStateOf("") }
    val slotShapes = remember { mutableStateListOf<Int>() }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isVerifyingError by remember { mutableStateOf(false) }
    var shakeTrigger by remember { mutableIntStateOf(0) }
    var biometricAutoLaunched by remember { mutableStateOf(false) }

    BackHandler(enabled = true) {
        (context as? Activity)?.moveTaskToBack(true)
    }

    LaunchedEffect(settings.biometricEnabled, onRequestBiometric) {
        if (settings.biometricEnabled && onRequestBiometric != null && !biometricAutoLaunched) {
            biometricAutoLaunched = true
            onRequestBiometric()
        }
    }

    LaunchedEffect(isVerifyingError) {
        if (!isVerifyingError) return@LaunchedEffect
        delay(320L)
        pinInput = ""
        slotShapes.clear()
        isVerifyingError = false
    }

    fun handleDigit(digit: Int) {
        if (isVerifyingError || pinInput.length >= APP_LOCK_PIN_LENGTH) return
        errorMessage = null
        val nextShape = AppLockCrypto.pickNextPinShapeIndex(slotShapes.lastOrNull())
        slotShapes.add(nextShape)
        val nextPin = pinInput + digit
        pinInput = nextPin
        if (nextPin.length == APP_LOCK_PIN_LENGTH) {
            if (onVerifyPin(nextPin)) {
                pinInput = ""
                slotShapes.clear()
                onUnlocked()
            } else {
                errorMessage = lang.pick("PIN salah. Coba lagi.", "Incorrect PIN. Try again.")
                isVerifyingError = true
                shakeTrigger += 1
            }
        }
    }

    fun handleBackspace() {
        if (isVerifyingError || pinInput.isEmpty()) return
        errorMessage = null
        pinInput = pinInput.dropLast(1)
        if (slotShapes.isNotEmpty()) {
            slotShapes.removeAt(slotShapes.lastIndex)
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.weight(0.6f))

            Image(
                painter = painterResource(id = R.drawable.img_valry_brand_icon),
                contentDescription = "Valry",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(18.dp)),
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = tr("Valry Terkunci", "Valry Locked"),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (settings.biometricEnabled && onRequestBiometric != null) {
                    tr(
                        "Masukkan PIN 6 digit atau gunakan biometrik",
                        "Enter your 6-digit PIN or use biometrics",
                    )
                } else {
                    tr("Masukkan PIN 6 digit untuk membuka", "Enter your 6-digit PIN to unlock")
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(28.dp))

            ExpressivePinIndicatorRow(
                enteredLength = pinInput.length,
                slotShapeIndices = slotShapes.toList(),
                isError = isVerifyingError,
                shakeTrigger = shakeTrigger,
                animationsEnabled = animationsEnabled,
            )

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier.height(22.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (errorMessage != null) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            Spacer(modifier = Modifier.weight(0.8f))

            ExpressivePinPad(
                onDigit = ::handleDigit,
                onBackspace = ::handleBackspace,
                showBiometricButton = settings.biometricEnabled && onRequestBiometric != null,
                onBiometricClick = { onRequestBiometric?.invoke() },
                enabled = !isVerifyingError,
                animationsEnabled = animationsEnabled,
                modifier = Modifier.padding(horizontal = 8.dp),
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private enum class AppLockSheetMode {
    OVERVIEW,
    SETUP_ENTER,
    SETUP_CONFIRM,
    VERIFY_FOR_CHANGE,
    VERIFY_FOR_DISABLE,
}

@Composable
fun AppLockSettingsSheet(
    settings: AppLockSettings,
    biometricAvailable: Boolean,
    onVerifyPin: (String) -> Boolean,
    onSavePin: (pin: String, enableBiometric: Boolean?) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onSelectTimeout: (AppLockTimeout) -> Unit,
    onDisableLock: () -> Unit,
    onShowMessage: (String) -> Unit,
    onClose: () -> Unit,
) {
    val lang = ValryThemeTokens.language
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    var mode by remember { mutableStateOf(AppLockSheetMode.OVERVIEW) }
    var firstPin by remember { mutableStateOf("") }
    var pinInput by remember { mutableStateOf("") }
    val slotShapes = remember { mutableStateListOf<Int>() }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isPinError by remember { mutableStateOf(false) }
    var shakeTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(isPinError) {
        if (!isPinError) return@LaunchedEffect
        delay(300L)
        pinInput = ""
        slotShapes.clear()
        isPinError = false
    }

    fun resetPinBuffer() {
        pinInput = ""
        slotShapes.clear()
        errorMessage = null
        isPinError = false
    }

    fun handleSheetDigit(digit: Int) {
        if (isPinError || pinInput.length >= APP_LOCK_PIN_LENGTH) return
        errorMessage = null
        slotShapes.add(AppLockCrypto.pickNextPinShapeIndex(slotShapes.lastOrNull()))
        val nextPin = pinInput + digit
        pinInput = nextPin
        if (nextPin.length < APP_LOCK_PIN_LENGTH) return

        when (mode) {
            AppLockSheetMode.SETUP_ENTER -> {
                firstPin = nextPin
                resetPinBuffer()
                mode = AppLockSheetMode.SETUP_CONFIRM
            }
            AppLockSheetMode.SETUP_CONFIRM -> {
                if (nextPin == firstPin) {
                    val autoBiometric = if (!settings.enabled && biometricAvailable) true else null
                    onSavePin(nextPin, autoBiometric)
                    onShowMessage(
                        lang.pick("Kunci aplikasi 6 digit aktif", "6-digit app lock enabled"),
                    )
                    firstPin = ""
                    resetPinBuffer()
                    mode = AppLockSheetMode.OVERVIEW
                } else {
                    errorMessage = lang.pick("PIN tidak sama, ulangi dari awal", "PINs did not match, try again")
                    isPinError = true
                    shakeTrigger += 1
                }
            }
            AppLockSheetMode.VERIFY_FOR_CHANGE -> {
                if (onVerifyPin(nextPin)) {
                    resetPinBuffer()
                    mode = AppLockSheetMode.SETUP_ENTER
                } else {
                    errorMessage = lang.pick("PIN saat ini salah", "Current PIN is incorrect")
                    isPinError = true
                    shakeTrigger += 1
                }
            }
            AppLockSheetMode.VERIFY_FOR_DISABLE -> {
                if (onVerifyPin(nextPin)) {
                    onDisableLock()
                    onShowMessage(
                        lang.pick("Kunci aplikasi dimatikan", "App lock disabled"),
                    )
                    resetPinBuffer()
                    mode = AppLockSheetMode.OVERVIEW
                } else {
                    errorMessage = lang.pick("PIN salah", "Incorrect PIN")
                    isPinError = true
                    shakeTrigger += 1
                }
            }
            AppLockSheetMode.OVERVIEW -> Unit
        }
    }

    fun handleSheetBackspace() {
        if (isPinError || pinInput.isEmpty()) return
        errorMessage = null
        pinInput = pinInput.dropLast(1)
        if (slotShapes.isNotEmpty()) {
            slotShapes.removeAt(slotShapes.lastIndex)
        }
    }

    val immediateLabel = tr("Langsung", "Immediate")
    val oneMinuteLabel = tr("1 menit", "1 min")
    val fiveMinutesLabel = tr("5 menit", "5 min")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AnimatedContent(
            targetState = mode,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "app_lock_sheet_mode",
        ) { activeMode ->
            if (activeMode == AppLockSheetMode.OVERVIEW) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = tr("Kunci Aplikasi", "App Lock"),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = if (settings.enabled) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (settings.enabled) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (settings.enabled) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = null,
                                    tint = if (settings.enabled) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (settings.enabled) {
                                        tr("Aktif · PIN 6 Digit", "Active · 6-Digit PIN")
                                    } else {
                                        tr("Belum Aktif", "Not Enabled")
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (settings.enabled) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                                Text(
                                    text = tr(
                                        "PIN disimpan sebagai hash lokal di perangkat ini",
                                        "PIN is stored only as a local hash on this device",
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (settings.enabled) {
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    }

                    if (!settings.enabled) {
                        Button(
                            onClick = {
                                resetPinBuffer()
                                mode = AppLockSheetMode.SETUP_ENTER
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        ) {
                            Text(
                                text = tr("Atur PIN 6 Digit", "Set 6-Digit PIN"),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    } else {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Fingerprint,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tr("Buka dengan Biometrik", "Unlock with Biometrics"),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (biometricAvailable) {
                                            tr(
                                                "Sidik jari atau Face Unlock dari perangkat",
                                                "Use device fingerprint or Face Unlock",
                                            )
                                        } else {
                                            tr(
                                                "Biometrik belum terdaftar di perangkat ini",
                                                "No biometrics enrolled on this device",
                                            )
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Switch(
                                    checked = settings.biometricEnabled && biometricAvailable,
                                    enabled = biometricAvailable,
                                    onCheckedChange = onToggleBiometric,
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = tr("Jeda Kunci Otomatis", "Auto-Lock Delay"),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            ExpressiveSegmentedControl(
                                items = AppLockTimeout.entries,
                                selectedItem = settings.timeout,
                                onItemSelected = onSelectTimeout,
                                label = { timeout ->
                                    when (timeout) {
                                        AppLockTimeout.IMMEDIATE -> immediateLabel
                                        AppLockTimeout.ONE_MINUTE -> oneMinuteLabel
                                        AppLockTimeout.FIVE_MINUTES -> fiveMinutesLabel
                                    }
                                },
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    resetPinBuffer()
                                    mode = AppLockSheetMode.VERIFY_FOR_CHANGE
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                                shape = RoundedCornerShape(16.dp),
                            ) {
                                Text(tr("Ubah PIN", "Change PIN"), maxLines = 1)
                            }
                            TextButton(
                                onClick = {
                                    resetPinBuffer()
                                    mode = AppLockSheetMode.VERIFY_FOR_DISABLE
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                            ) {
                                Text(
                                    text = tr("Matikan Kunci", "Disable Lock"),
                                    color = MaterialTheme.colorScheme.error,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    TextButton(
                        onClick = onClose,
                        modifier = Modifier
                            .align(Alignment.End)
                            .heightIn(min = 44.dp),
                    ) {
                        Text(tr("Tutup", "Close"))
                    }
                }
            } else {
                val title = when (activeMode) {
                    AppLockSheetMode.SETUP_ENTER -> tr("Buat PIN 6 Digit", "Create 6-Digit PIN")
                    AppLockSheetMode.SETUP_CONFIRM -> tr("Konfirmasi PIN", "Confirm PIN")
                    AppLockSheetMode.VERIFY_FOR_CHANGE -> tr("Verifikasi PIN Lama", "Verify Current PIN")
                    AppLockSheetMode.VERIFY_FOR_DISABLE -> tr("Matikan Kunci Aplikasi", "Disable App Lock")
                    AppLockSheetMode.OVERVIEW -> ""
                }
                val subtitle = when (activeMode) {
                    AppLockSheetMode.SETUP_ENTER -> tr(
                        "Pilih 6 angka yang mudah kamu ingat",
                        "Choose 6 digits you can easily remember",
                    )
                    AppLockSheetMode.SETUP_CONFIRM -> tr(
                        "Masukkan ulang 6 angka yang sama",
                        "Re-enter the same 6 digits",
                    )
                    AppLockSheetMode.VERIFY_FOR_CHANGE -> tr(
                        "Masukkan PIN saat ini sebelum membuat yang baru",
                        "Enter your current PIN before setting a new one",
                    )
                    AppLockSheetMode.VERIFY_FOR_DISABLE -> tr(
                        "Masukkan PIN untuk menonaktifkan kunci aplikasi",
                        "Enter your PIN to turn off app lock",
                    )
                    AppLockSheetMode.OVERVIEW -> ""
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    ExpressivePinIndicatorRow(
                        enteredLength = pinInput.length,
                        slotShapeIndices = slotShapes.toList(),
                        isError = isPinError,
                        shakeTrigger = shakeTrigger,
                        animationsEnabled = animationsEnabled,
                    )

                    Box(
                        modifier = Modifier.height(20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (errorMessage != null) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }

                    ExpressivePinPad(
                        onDigit = ::handleSheetDigit,
                        onBackspace = ::handleSheetBackspace,
                        showBiometricButton = false,
                        onBiometricClick = {},
                        enabled = !isPinError,
                        animationsEnabled = animationsEnabled,
                    )

                    TextButton(
                        onClick = {
                            firstPin = ""
                            resetPinBuffer()
                            mode = AppLockSheetMode.OVERVIEW
                        },
                        modifier = Modifier
                            .align(Alignment.Start)
                            .heightIn(min = 44.dp),
                    ) {
                        Text(tr("Kembali", "Back"))
                    }
                }
            }
        }
    }
}
