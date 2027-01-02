package com.valry.app.ui

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.valry.app.core.designsystem.component.FluidMorphSheet
import com.valry.app.core.designsystem.component.formatInsufficientBalanceMessage
import com.valry.app.core.designsystem.motion.BoundsHolder
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.theme.ValryPreferencesController
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.i18n.localizedActionLabel
import com.valry.app.core.i18n.pick
import com.valry.app.core.i18n.tr
import com.valry.app.core.reminder.DailyReminderScheduler
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.data.remote.GuestDataMigrationChoice
import com.valry.app.data.repository.AuthMode
import com.valry.app.data.repository.AuthStage
import com.valry.app.data.repository.DraftApprovalResult
import com.valry.app.data.repository.shouldOfferSampleDataForStage
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.PlannedBill
import com.valry.app.domain.model.PlanningSection
import com.valry.app.domain.model.SavingGoal
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.model.Wallet
import com.valry.app.domain.model.WalletSummary
import com.valry.app.domain.notifcapture.DetectedTransactionDraft
import com.valry.app.domain.notifcapture.TransferPairCandidate
import com.valry.app.domain.transaction.TransactionPeriodFilter
import com.valry.app.domain.transaction.TransactionSortOrder
import com.valry.app.ui.auth.AuthViewModel
import com.valry.app.ui.auth.GuestGoogleUpgradeSheet
import com.valry.app.ui.auth.LegalDocumentSheet
import com.valry.app.ui.auth.LegalDocumentType
import com.valry.app.ui.auth.rememberGooglePickerTrigger
import com.valry.app.ui.category.CategoryEditorSheet
import com.valry.app.ui.category.CategoryManageScreen
import com.valry.app.ui.category.CategoryViewModel
import com.valry.app.ui.home.HomeScreen
import com.valry.app.ui.home.HomeViewModel
import com.valry.app.ui.home.components.DeepGeminiAnalysisSheet
import com.valry.app.ui.navigation.GlassBottomDock
import java.time.LocalDate
import com.valry.app.ui.navigation.ValryTab
import com.valry.app.ui.navigation.rememberDockFabConfig
import com.valry.app.ui.navigation.rememberTintedLiquidGlassStyle
import com.valry.app.ui.navigation.resolveActionGlassSpec
import com.valry.app.ui.notifcapture.NotificationCaptureSheet
import com.valry.app.ui.notifcapture.NotificationCaptureViewModel
import com.valry.app.ui.planning.BillEditorSheet
import com.valry.app.ui.planning.BudgetEditorSheet
import com.valry.app.ui.planning.BudgetScopePickerSheet
import com.valry.app.ui.planning.GoalColorPickerSheet
import com.valry.app.ui.planning.GoalDepositSheet
import com.valry.app.ui.planning.GoalEditorSheet
import com.valry.app.ui.planning.GoalIconPickerSheet
import com.valry.app.ui.planning.PlanningCategoryPickerSheet
import com.valry.app.ui.planning.PlanningScreen
import com.valry.app.ui.planning.PlanningViewModel
import com.valry.app.core.security.AppLockBiometricHelper
import com.valry.app.ui.security.AppLockSettingsSheet
import com.valry.app.ui.security.AppLockViewModel
import com.valry.app.ui.settings.AppearanceSettingsSheet
import com.valry.app.ui.settings.ClearTransactionsConfirmSheet
import com.valry.app.ui.settings.DailyReminderSheet
import com.valry.app.ui.settings.JsonBackupSheet
import com.valry.app.ui.settings.LanguageSettingsSheet
import com.valry.app.ui.settings.ProfileEditorSheet
import com.valry.app.ui.settings.SettingsScreen
import com.valry.app.ui.settings.SettingsViewModel
import com.valry.app.ui.settings.SignOutConfirmSheet
import com.valry.app.ui.settings.UpdatesAndChangelogSheet
import com.valry.app.ui.splitbill.SplitBillSheet
import com.valry.app.ui.transaction.AddEditTransactionSheet
import com.valry.app.ui.transaction.TransactionCategoryPickerSheet
import com.valry.app.ui.transaction.TransactionSheetViewModel
import com.valry.app.ui.transaction.TransactionWalletPickerSheet
import com.valry.app.ui.transactions.TransactionCategoryFilterSheet
import com.valry.app.ui.transactions.TransactionPeriodFilterSheet
import com.valry.app.ui.transactions.TransactionSearchSheet
import com.valry.app.ui.transactions.TransactionTypeSortSheet
import com.valry.app.ui.transactions.TransactionWalletFilterSheet
import com.valry.app.ui.transactions.TransactionsScreen
import com.valry.app.ui.transactions.TransactionsViewModel
import com.valry.app.ui.wallet.WalletColorPickerSheet
import com.valry.app.ui.wallet.WalletDeleteSheet
import com.valry.app.ui.wallet.WalletEditorSheet
import com.valry.app.ui.wallet.WalletIconPickerSheet
import com.valry.app.ui.wallet.WalletScreen
import com.valry.app.ui.wallet.WalletTransferSheet
import com.valry.app.ui.wallet.WalletViewModel
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape
import dev.chrisbanes.haze.glass.GlassReducedMotionPolicy
import dev.chrisbanes.haze.glass.GlassTransformPivot
import dev.chrisbanes.haze.glass.GlassTransformTarget
import dev.chrisbanes.haze.glass.hazeGlass
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private data class CategoryEditorRequest(
    val editingCategory: Category?,
    val initialType: TransactionType,
    val linkToTransactionSheet: Boolean,
)

private sealed interface PlanningSheetRequest {
    data class Budget(
        val categoryId: Long?,
        val initialAmount: Long,
        val existingBudgetId: Long?,
    ) : PlanningSheetRequest

    data class Bill(val editingBill: PlannedBill?) : PlanningSheetRequest
    data class Goal(val editingGoal: SavingGoal?) : PlanningSheetRequest
    data class Deposit(val goal: SavingGoal) : PlanningSheetRequest
}

private data class WalletEditorRequest(
    val editingWallet: Wallet?,
)

private data class WalletDeleteRequest(
    val initialSummary: WalletSummary,
)

private enum class WalletStylePickerModal {
    COLOR,
    ICON,
}

private enum class PlanningSubPickerModal {
    BUDGET_SCOPE,
    BILL_CATEGORY,
    GOAL_COLOR,
    GOAL_ICON,
}

private data class WalletTransferRequest(
    val initialFromWallet: Wallet?,
    val initialToWalletId: Long? = null,
    val initialAmount: Long = 0L,
    val initialAdminFee: Long? = null,
    val initialFeeMode: com.valry.app.domain.wallet.TransferFeeMode? = null,
    val initialNote: String = "",
    val linkedDraftPairIds: Pair<Long, Long>? = null,
)

private enum class TransactionModalSheet {
    TYPE_SORT,
    CATEGORY,
    PERIOD,
    WALLET,
    SEARCH,
}

private enum class TransactionPickerModal {
    CATEGORY,
    WALLET,
}

private enum class SettingsModalSheet {
    PROFILE,
    APP_LOCK,
    APPEARANCE,
    LANGUAGE,
    DAILY_REMINDER,
    NOTIFICATION_CAPTURE,
    JSON_BACKUP,
    CLEAR_TRANSACTIONS_CONFIRM,
    UPDATES_AND_CHANGELOG,
    LEGAL_DOCS,
    SIGN_OUT_CONFIRM,
    GUEST_GOOGLE_UPGRADE,
}

@Composable
fun ValryRootScreen(
    preferencesController: ValryPreferencesController,
    modifier: Modifier = Modifier,
    authViewModel: AuthViewModel = hiltViewModel(),
    pendingEditDraftId: Long? = null,
    onPendingEditDraftConsumed: () -> Unit = {},
    pendingQuickAddType: TransactionType? = null,
    onPendingQuickAddConsumed: () -> Unit = {},
) {
    val prefs = preferencesController.preferences
    val lang = ValryThemeTokens.language
    val valryColors = ValryThemeTokens.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val hazeState = rememberHazeState()
    val backdropInput = remember(hazeState) { HazeInput.Backdrop(hazeState) }
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    val homeViewModel: HomeViewModel = hiltViewModel()
    val transactionsViewModel: TransactionsViewModel = hiltViewModel()
    val walletViewModel: WalletViewModel = hiltViewModel()
    val planningViewModel: PlanningViewModel = hiltViewModel()
    val settingsViewModel: SettingsViewModel = hiltViewModel()
    val categoryViewModel: CategoryViewModel = hiltViewModel()
    val transactionSheetViewModel: TransactionSheetViewModel = hiltViewModel()
    val notificationCaptureViewModel: NotificationCaptureViewModel = hiltViewModel()
    val appLockViewModel: AppLockViewModel = hiltViewModel()

    val appLockSettings by appLockViewModel.settings.collectAsStateWithLifecycle()
    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val geminiAnalysisState by homeViewModel.geminiAnalysisState.collectAsStateWithLifecycle()
    val transactionsState by transactionsViewModel.uiState.collectAsStateWithLifecycle()
    val walletState by walletViewModel.uiState.collectAsStateWithLifecycle()
    val planningState by planningViewModel.uiState.collectAsStateWithLifecycle()
    val transactionSheetState by transactionSheetViewModel.uiState.collectAsStateWithLifecycle()
    val settingsUpdateState by settingsViewModel.updateState.collectAsStateWithLifecycle()
    val settingsBackupState by settingsViewModel.backupState.collectAsStateWithLifecycle()
    val localBackupSummary by settingsViewModel.localBackupSummary.collectAsStateWithLifecycle()
    val autoBackupSettings by settingsViewModel.autoBackupSettings.collectAsStateWithLifecycle()
    val backupEncryptionSettings by settingsViewModel.backupEncryptionSettings.collectAsStateWithLifecycle()
    val isRunningAutoBackup by settingsViewModel.isRunningAutoBackup.collectAsStateWithLifecycle()
    val cloudSyncState by settingsViewModel.cloudSyncState.collectAsStateWithLifecycle()
    val meSnapshot by settingsViewModel.meSnapshotState.collectAsStateWithLifecycle()
    val isClearingTransactions by settingsViewModel.isClearingTransactions.collectAsStateWithLifecycle()
    val authStage by settingsViewModel.authStage.collectAsStateWithLifecycle()
    val authUiState by authViewModel.authUiState.collectAsStateWithLifecycle()
    val guestDataSummary by authViewModel.guestDataSummary.collectAsStateWithLifecycle()
    val notifCaptureState by notificationCaptureViewModel.uiState.collectAsStateWithLifecycle()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationCaptureViewModel.refreshSystemAccess()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val tabs = ValryTab.entries
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { tabs.size })
    var selectedTab by remember { mutableStateOf(ValryTab.HOME) }

    LaunchedEffect(selectedTab, animationsEnabled) {
        val targetIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
        if (pagerState.currentPage != targetIndex || pagerState.currentPageOffsetFraction != 0f) {
            if (animationsEnabled) {
                pagerState.animateScrollToPage(
                    page = targetIndex,
                    animationSpec = MotionSpecs.TabPagerSpring,
                )
            } else {
                pagerState.scrollToPage(targetIndex)
            }
        }
    }

    var isTxSpeedDialExpanded by remember { mutableStateOf(false) }

    var showTransactionSheet by remember { mutableStateOf(false) }
    var activeTxPicker by remember { mutableStateOf<TransactionPickerModal?>(null) }
    var lastTxPicker by remember { mutableStateOf<TransactionPickerModal?>(null) }
    if (activeTxPicker != null) {
        lastTxPicker = activeTxPicker
    }
    var txPickerOriginBounds by remember { mutableStateOf<Rect?>(null) }
    var txPickerOriginColor by remember { mutableStateOf(Color.Unspecified) }
    var txPickerProgress by remember { mutableFloatStateOf(0f) }

    var showSplitBillSheet by remember { mutableStateOf(false) }
    var splitBillFromTransactionSheet by remember { mutableStateOf(false) }
    var splitBillOriginBounds by remember { mutableStateOf<Rect?>(null) }
    var splitBillSheetProgress by remember { mutableFloatStateOf(0f) }

    var categoryEditorRequest by remember { mutableStateOf<CategoryEditorRequest?>(null) }
    var lastCategoryEditorRequest by remember { mutableStateOf<CategoryEditorRequest?>(null) }
    if (categoryEditorRequest != null) {
        lastCategoryEditorRequest = categoryEditorRequest
    }

    var walletEditorRequest by remember { mutableStateOf<WalletEditorRequest?>(null) }
    var lastWalletEditorRequest by remember { mutableStateOf<WalletEditorRequest?>(null) }
    if (walletEditorRequest != null) {
        lastWalletEditorRequest = walletEditorRequest
    }
    var walletEditorColorKey by remember { mutableStateOf("indigo") }
    var walletEditorIconKey by remember { mutableStateOf("wallet") }
    var activeWalletPicker by remember { mutableStateOf<WalletStylePickerModal?>(null) }
    var lastWalletPicker by remember { mutableStateOf<WalletStylePickerModal?>(null) }
    if (activeWalletPicker != null) {
        lastWalletPicker = activeWalletPicker
    }
    var walletPickerOriginBounds by remember { mutableStateOf<Rect?>(null) }
    var walletPickerProgress by remember { mutableFloatStateOf(0f) }

    var walletTransferRequest by remember { mutableStateOf<WalletTransferRequest?>(null) }
    var lastWalletTransferRequest by remember { mutableStateOf<WalletTransferRequest?>(null) }
    if (walletTransferRequest != null) {
        lastWalletTransferRequest = walletTransferRequest
    }

    var walletDeleteRequest by remember { mutableStateOf<WalletDeleteRequest?>(null) }
    var lastWalletDeleteRequest by remember { mutableStateOf<WalletDeleteRequest?>(null) }
    if (walletDeleteRequest != null) {
        lastWalletDeleteRequest = walletDeleteRequest
    }

    var planningSheetRequest by remember { mutableStateOf<PlanningSheetRequest?>(null) }
    var lastPlanningSheetRequest by remember { mutableStateOf<PlanningSheetRequest?>(null) }
    if (planningSheetRequest != null) {
        lastPlanningSheetRequest = planningSheetRequest
    }
    var billEditorCategoryId by remember { mutableStateOf<Long?>(null) }
    var goalEditorColorKey by remember { mutableStateOf("indigo") }
    var goalEditorIconKey by remember { mutableStateOf("flag") }
    var activePlanningPicker by remember { mutableStateOf<PlanningSubPickerModal?>(null) }
    var lastPlanningPicker by remember { mutableStateOf<PlanningSubPickerModal?>(null) }
    if (activePlanningPicker != null) {
        lastPlanningPicker = activePlanningPicker
    }
    var planningPickerOriginBounds by remember { mutableStateOf<Rect?>(null) }
    var planningPickerProgress by remember { mutableFloatStateOf(0f) }

    var showCategoryManagerSheet by remember { mutableStateOf(false) }
    var activeSettingsModal by remember { mutableStateOf<SettingsModalSheet?>(null) }
    var lastSettingsModal by remember { mutableStateOf<SettingsModalSheet?>(null) }
    if (activeSettingsModal != null) {
        lastSettingsModal = activeSettingsModal
    }

    var activeTransactionModal by remember { mutableStateOf<TransactionModalSheet?>(null) }
    var lastTransactionModal by remember { mutableStateOf<TransactionModalSheet?>(null) }
    if (activeTransactionModal != null) {
        lastTransactionModal = activeTransactionModal
    }
    var transactionModalSession by remember { mutableIntStateOf(0) }
    var transactionModalOriginBounds by remember { mutableStateOf<Rect?>(null) }
    var transactionModalOriginColor by remember { mutableStateOf(Color.Unspecified) }
    var transactionModalOriginCorner by remember { mutableStateOf(100.dp) }
    var transactionModalProgress by remember { mutableFloatStateOf(0f) }

    var showGeminiInsightsSheet by remember { mutableStateOf(false) }
    var geminiOriginBounds by remember { mutableStateOf<Rect?>(null) }
    var geminiSheetProgress by remember { mutableFloatStateOf(0f) }

    var isFloatingSearchVisible by remember { mutableStateOf(true) }
    val floatingSearchBounds = remember { BoundsHolder() }

    LaunchedEffect(selectedTab) {
        if (selectedTab == ValryTab.TRANSACTIONS) {
            isFloatingSearchVisible = true
        }
    }

    val contextualFabBounds = remember { BoundsHolder() }

    var transactionOriginBounds by remember { mutableStateOf<Rect?>(null) }
    var transactionOriginColor by remember { mutableStateOf(Color.Unspecified) }
    var transactionOriginCorner by remember { mutableStateOf(22.dp) }
    var transactionOriginIsFab by remember { mutableStateOf(true) }

    var categoryOriginBounds by remember { mutableStateOf<Rect?>(null) }
    var categoryOriginColor by remember { mutableStateOf(Color.Unspecified) }
    var categoryOriginCorner by remember { mutableStateOf(22.dp) }

    var secondaryOriginBounds by remember { mutableStateOf<Rect?>(null) }
    var secondaryOriginColor by remember { mutableStateOf(Color.Unspecified) }
    var secondaryOriginCorner by remember { mutableStateOf(22.dp) }

    var transactionSheetProgress by remember { mutableFloatStateOf(0f) }
    var categorySheetProgress by remember { mutableFloatStateOf(0f) }
    var secondarySheetProgress by remember { mutableFloatStateOf(0f) }
    var tertiarySheetProgress by remember { mutableFloatStateOf(0f) }

    val sheetSurfaceColor = MaterialTheme.colorScheme.surfaceContainerLow
    val primaryFabOriginColor = MaterialTheme.colorScheme.primaryContainer
    val primaryCtaColor = MaterialTheme.colorScheme.primary
    val tonalCtaColor = MaterialTheme.colorScheme.secondaryContainer
    val rowOriginColor = MaterialTheme.colorScheme.surfaceContainerLow
    val chipIdleOriginColor = MaterialTheme.colorScheme.surfaceContainer
    val chipOriginColor = MaterialTheme.colorScheme.secondaryContainer

    val anySheetOpen = showTransactionSheet ||
        activeTxPicker != null ||
        categoryEditorRequest != null ||
        walletEditorRequest != null ||
        activeWalletPicker != null ||
        walletTransferRequest != null ||
        walletDeleteRequest != null ||
        planningSheetRequest != null ||
        activePlanningPicker != null ||
        activeTransactionModal != null ||
        showCategoryManagerSheet ||
        activeSettingsModal != null ||
        showGeminiInsightsSheet

    val homePeriodLabel = when (homeState.period) {
        com.valry.app.domain.model.AnalyticsPeriod.TODAY -> lang.pick("Hari Ini", "Today")
        com.valry.app.domain.model.AnalyticsPeriod.SEVEN_DAYS -> lang.pick("7 Hari Terakhir", "Last 7 Days")
        com.valry.app.domain.model.AnalyticsPeriod.MONTH ->
            com.valry.app.core.util.DateRangeHelper.formatMonthYear(homeState.anchorMonth, lang)
        com.valry.app.domain.model.AnalyticsPeriod.THREE_MONTHS -> lang.pick("3 Bulan Terakhir", "Last 3 Months")
    }
    val homeTodayLabel = com.valry.app.core.util.DateRangeHelper.formatFullDate(
        epochDay = LocalDate.now().toEpochDay(),
        language = lang,
    )
    val activeAdvisorSnapshot = remember(
        homeState.advisorSnapshot,
        prefs.displayName,
        lang,
        homePeriodLabel,
        homeTodayLabel,
    ) {
        homeState.advisorSnapshot.withPresentation(
            displayName = prefs.displayName,
            language = lang,
            localizedPeriodLabel = homePeriodLabel,
            todayDateLabel = homeTodayLabel,
        )
    }

    LaunchedEffect(selectedTab, anySheetOpen) {
        if (selectedTab !in setOf(ValryTab.HOME, ValryTab.TRANSACTIONS) || anySheetOpen) {
            isTxSpeedDialExpanded = false
        }
    }

    BackHandler(enabled = !anySheetOpen && isTxSpeedDialExpanded) {
        isTxSpeedDialExpanded = false
    }

    BackHandler(enabled = !anySheetOpen && !isTxSpeedDialExpanded && selectedTab != ValryTab.HOME) {
        selectedTab = ValryTab.HOME
    }

    fun showUndoDeleteSnackbar() {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = lang.pick("Transaksi dihapus", "Transaction deleted"),
                actionLabel = lang.pick("Urungkan", "Undo"),
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                transactionsViewModel.undoDelete()
            }
        }
    }

    fun showInfoSnackbar(message: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short,
            )
        }
    }

    fun openQuickAddFromSpeedDial(
        type: TransactionType,
        originBounds: Rect?,
        originColor: Color,
    ) {
        isTxSpeedDialExpanded = false
        transactionSheetViewModel.startNew(defaultType = type)
        transactionOriginBounds = originBounds ?: contextualFabBounds.rect
        transactionOriginColor = originColor
        transactionOriginCorner = 20.dp
        transactionOriginIsFab = false
        showTransactionSheet = true
    }

    fun openQuickAddFromCta(@Suppress("UNUSED_PARAMETER") originBounds: Rect?) {
        isTxSpeedDialExpanded = true
    }

    fun openEditTransaction(transaction: Transaction, originBounds: Rect?) {
        isTxSpeedDialExpanded = false
        transactionSheetViewModel.startEdit(transaction)
        transactionOriginBounds = originBounds ?: contextualFabBounds.rect
        transactionOriginColor = if (originBounds != null) rowOriginColor else primaryFabOriginColor
        transactionOriginCorner = 22.dp
        transactionOriginIsFab = false
        showTransactionSheet = true
    }

    fun openEditDraft(draft: DetectedTransactionDraft) {
        isTxSpeedDialExpanded = false
        transactionSheetViewModel.startFromDetectedDraft(draft)
        transactionOriginBounds = contextualFabBounds.rect
        transactionOriginColor = rowOriginColor
        transactionOriginCorner = 22.dp
        transactionOriginIsFab = false
        showTransactionSheet = true
    }

    fun handleApproveDraft(draft: DetectedTransactionDraft) {
        notificationCaptureViewModel.approveDraft(draft) { result ->
            when (result) {
                is DraftApprovalResult.Saved -> showInfoSnackbar(
                    lang.pick("Draft disimpan ke transaksi", "Draft saved to transactions"),
                )
                is DraftApprovalResult.InsufficientBalance -> showInfoSnackbar(
                    formatInsufficientBalanceMessage(
                        check = result.check,
                        isEnglish = lang == ValryLanguage.ENGLISH,
                    ),
                )
                DraftApprovalResult.AlreadyRecorded -> showInfoSnackbar(
                    lang.pick(
                        "Transaksi serupa sudah tercatat sebelumnya",
                        "A matching transaction is already recorded",
                    ),
                )
                DraftApprovalResult.NotFound -> showInfoSnackbar(
                    lang.pick("Draft sudah diproses atau tidak ditemukan", "Draft already handled or missing"),
                )
            }
        }
    }

    fun handleMergeTransferPair(pair: TransferPairCandidate) {
        notificationCaptureViewModel.mergeTransferPair(pair) { result ->
            when (result) {
                is DraftApprovalResult.Saved -> showInfoSnackbar(
                    lang.pick(
                        "Digabung menjadi Transfer antar dompet",
                        "Merged as a wallet Transfer",
                    ),
                )
                is DraftApprovalResult.InsufficientBalance -> showInfoSnackbar(
                    formatInsufficientBalanceMessage(
                        check = result.check,
                        isEnglish = lang == ValryLanguage.ENGLISH,
                    ),
                )
                DraftApprovalResult.AlreadyRecorded -> showInfoSnackbar(
                    lang.pick(
                        "Transaksi serupa sudah tercatat sebelumnya",
                        "A matching transaction is already recorded",
                    ),
                )
                DraftApprovalResult.NotFound -> {
                    val activeWallets = walletState.walletSummaries.map { it.wallet }
                    if (activeWallets.size >= 2) {
                        val fromWallet = pair.fromWalletId?.let { id ->
                            activeWallets.firstOrNull { it.id == id }
                        } ?: activeWallets.first()
                        secondaryOriginBounds = contextualFabBounds.rect
                        secondaryOriginColor = tonalCtaColor
                        secondaryOriginCorner = 22.dp
                        walletTransferRequest = WalletTransferRequest(
                            initialFromWallet = fromWallet,
                            initialToWalletId = pair.toWalletId,
                            initialAmount = pair.amount,
                            initialAdminFee = pair.adminFee,
                            initialFeeMode = if (pair.adminFee > 0L) {
                                com.valry.app.domain.wallet.TransferFeeMode.DEDUCT_FROM_INFLOW
                            } else {
                                null
                            },
                            initialNote = "${pair.outflowDraft.sourceAppName} -> ${pair.inflowDraft.sourceAppName}",
                            linkedDraftPairIds = pair.outflowDraft.id to pair.inflowDraft.id,
                        )
                    } else {
                        showInfoSnackbar(
                            lang.pick(
                                "Tambahkan minimal 2 dompet untuk menggabungkan Transfer",
                                "Add at least 2 wallets to merge a Transfer",
                            ),
                        )
                    }
                }
            }
        }
    }

    LaunchedEffect(pendingEditDraftId) {
        val draftId = pendingEditDraftId ?: return@LaunchedEffect
        val loaded = notificationCaptureViewModel.getDraftById(draftId)
        if (loaded != null) {
            openEditDraft(loaded)
        }
        onPendingEditDraftConsumed()
    }

    LaunchedEffect(pendingQuickAddType) {
        val targetType = pendingQuickAddType ?: return@LaunchedEffect
        val originColor = if (targetType == TransactionType.INCOME) {
            valryColors.positiveContainer
        } else {
            valryColors.negativeContainer
        }
        openQuickAddFromSpeedDial(
            type = targetType,
            originBounds = null,
            originColor = originColor,
        )
        onPendingQuickAddConsumed()
    }

    fun openWalletEditor(wallet: Wallet?, originBounds: Rect?, fromFab: Boolean = false) {
        secondaryOriginBounds = originBounds ?: contextualFabBounds.rect
        secondaryOriginColor = if (fromFab) primaryFabOriginColor else rowOriginColor
        secondaryOriginCorner = 22.dp
        walletEditorColorKey = wallet?.colorKey ?: "indigo"
        walletEditorIconKey = wallet?.iconKey ?: "wallet"
        activeWalletPicker = null
        walletEditorRequest = WalletEditorRequest(editingWallet = wallet)
    }

    fun openWalletTransfer(initialFrom: Wallet?, originBounds: Rect?) {
        secondaryOriginBounds = originBounds ?: contextualFabBounds.rect
        secondaryOriginColor = tonalCtaColor
        secondaryOriginCorner = 22.dp
        walletTransferRequest = WalletTransferRequest(initialFromWallet = initialFrom)
    }

    fun openWalletDelete(summary: WalletSummary, originBounds: Rect?) {
        secondaryOriginBounds = originBounds ?: contextualFabBounds.rect
        secondaryOriginColor = rowOriginColor
        secondaryOriginCorner = 18.dp
        walletDeleteRequest = WalletDeleteRequest(initialSummary = summary)
    }

    fun openPlanningSheet(request: PlanningSheetRequest, originBounds: Rect?, fromFab: Boolean = false) {
        secondaryOriginBounds = originBounds ?: contextualFabBounds.rect
        secondaryOriginColor = if (fromFab) primaryFabOriginColor else rowOriginColor
        secondaryOriginCorner = 22.dp
        activePlanningPicker = null
        when (request) {
            is PlanningSheetRequest.Bill -> {
                billEditorCategoryId = request.editingBill?.category?.id
                    ?: planningState.expenseCategories.firstOrNull()?.id
            }
            is PlanningSheetRequest.Goal -> {
                goalEditorColorKey = request.editingGoal?.colorKey ?: "indigo"
                goalEditorIconKey = request.editingGoal?.iconKey ?: "flag"
            }
            else -> Unit
        }
        planningSheetRequest = request
    }

    var guestUpgradeAuthMode by remember { mutableStateOf(AuthMode.SIGN_UP) }
    var guestUpgradeChoice by remember { mutableStateOf(GuestDataMigrationChoice.CARRY_OVER_LOCAL_DATA) }

    val triggerGuestUpgradePicker = rememberGooglePickerTrigger(
        isBusy = authUiState.isLoading,
        onSetBusy = authViewModel::setBusy,
        onCredentialSuccess = { credential ->
            authViewModel.submitGoogleCredential(
                credential = credential,
                preferencesController = preferencesController,
                modeOverride = guestUpgradeAuthMode,
                migrationChoice = guestUpgradeChoice,
                onSuccess = { result ->
                    activeSettingsModal = null
                    showInfoSnackbar(
                        if (result.carriedOverGuestData) {
                            lang.pick(
                                "Akun Google terhubung dan data Tamu siap disinkronkan",
                                "Google account linked and Guest data queued for Cloud sync",
                            )
                        } else {
                            lang.pick(
                                "Akun Google berhasil terhubung",
                                "Google account connected",
                            )
                        },
                    )
                },
            )
        },
        onCancelled = authViewModel::onGoogleSignInCancelled,
        onFailed = authViewModel::onGoogleSignInFailed,
    )

    fun openSettingsSheet(mode: SettingsModalSheet, originBounds: Rect?) {
        secondaryOriginBounds = originBounds
        secondaryOriginColor = if (mode == SettingsModalSheet.GUEST_GOOGLE_UPGRADE) primaryCtaColor else rowOriginColor
        secondaryOriginCorner = if (mode == SettingsModalSheet.GUEST_GOOGLE_UPGRADE) 16.dp else 24.dp
        if (mode == SettingsModalSheet.GUEST_GOOGLE_UPGRADE) {
            authViewModel.clearError()
            guestUpgradeAuthMode = AuthMode.SIGN_UP
        }
        activeSettingsModal = mode
    }

    fun openTransactionModal(
        mode: TransactionModalSheet,
        originBounds: Rect?,
        originColor: Color,
        originCorner: Dp = 100.dp,
    ) {
        transactionModalSession++
        transactionModalOriginBounds = originBounds
        transactionModalOriginColor = originColor
        transactionModalOriginCorner = originCorner
        activeTransactionModal = mode
    }

    fun handleContextualFabClick() {
        when (selectedTab) {
            ValryTab.HOME, ValryTab.TRANSACTIONS -> {
                isTxSpeedDialExpanded = !isTxSpeedDialExpanded
            }
            ValryTab.WALLETS -> openWalletEditor(wallet = null, originBounds = contextualFabBounds.rect, fromFab = true)
            ValryTab.PLANNING -> {
                val request = when (planningState.selectedSection) {
                    PlanningSection.BUDGET -> PlanningSheetRequest.Budget(
                        categoryId = null,
                        initialAmount = planningState.budgetOverview.overallLimitAmount ?: 0L,
                        existingBudgetId = planningState.budgetOverview.overallLimitId,
                    )
                    PlanningSection.BILLS -> PlanningSheetRequest.Bill(editingBill = null)
                    PlanningSection.GOALS -> PlanningSheetRequest.Goal(editingGoal = null)
                }
                openPlanningSheet(request = request, originBounds = contextualFabBounds.rect, fromFab = true)
            }
            ValryTab.SETTINGS -> Unit
        }
    }

    val fabConfig = rememberDockFabConfig(
        selectedTab = selectedTab,
        planningActionLabel = planningState.selectedSection.localizedActionLabel(lang),
        isSheetExpanded = showTransactionSheet || walletEditorRequest != null || planningSheetRequest != null,
        isSpeedDialExpanded = isTxSpeedDialExpanded,
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .hazeSource(state = hazeState)
                .graphicsLayer {
                    if (animationsEnabled) {
                        val topSheetProgress = maxOf(
                            transactionSheetProgress,
                            txPickerProgress,
                            categorySheetProgress,
                            secondarySheetProgress,
                            tertiarySheetProgress,
                            transactionModalProgress,
                            walletPickerProgress,
                            planningPickerProgress,
                            geminiSheetProgress,
                            splitBillSheetProgress,
                        ).coerceIn(0f, 1f)
                        val stageScale = lerp(1f, 0.968f, topSheetProgress)
                        scaleX = stageScale
                        scaleY = stageScale
                    }
                },
        ) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                userScrollEnabled = false,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val pageModifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .graphicsLayer {
                        val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                        val absOffset = abs(pageOffset)
                        if (absOffset >= 0.999f) {
                            alpha = 0f
                            scaleX = 1f
                            scaleY = 1f
                            translationX = 0f
                        } else if (animationsEnabled) {
                            val clamped = absOffset.coerceIn(0f, 1f)
                            alpha = lerp(1f, 0.2f, clamped)
                            val scale = lerp(1f, 0.965f, clamped)
                            scaleX = scale
                            scaleY = scale
                            translationX = 0f
                        } else {
                            alpha = 1f
                            scaleX = 1f
                            scaleY = 1f
                            translationX = 0f
                        }
                    }

                when (tabs[page]) {
                    ValryTab.HOME -> HomeScreen(
                        viewModel = homeViewModel,
                        displayName = prefs.displayName,
                        photoUrl = prefs.photoUrl,
                        hideWalletBalance = prefs.hideWalletBalance,
                        onToggleHideBalance = preferencesController.onToggleHideWalletBalance,
                        onProfileClick = { selectedTab = ValryTab.SETTINGS },
                        onOpenWallets = { selectedTab = ValryTab.WALLETS },
                        onOpenTransactionsByCategory = { categoryId, type ->
                            transactionsViewModel.openWithCategoryFilter(categoryId, type)
                            selectedTab = ValryTab.TRANSACTIONS
                        },
                        onAddFirstTransaction = ::openQuickAddFromCta,
                        modifier = pageModifier,
                        showLoadSampleData = shouldOfferSampleDataForStage(authStage),
                        onOpenTransactionsByType = { type ->
                            transactionsViewModel.openWithTypeFilter(type)
                            selectedTab = ValryTab.TRANSACTIONS
                        },
                        onOpenDeepAnalysis = { bounds ->
                            geminiOriginBounds = bounds
                            showGeminiInsightsSheet = true
                            homeViewModel.requestGeminiAnalysis(
                                displayName = prefs.displayName,
                                language = lang,
                                localizedPeriodLabel = homePeriodLabel,
                                forceRefresh = false,
                            )
                        },
                        pendingDrafts = notifCaptureState.pendingDrafts,
                        transferPairs = notifCaptureState.transferPairs,
                        draftWallets = notifCaptureState.wallets,
                        onApproveDraft = ::handleApproveDraft,
                        onEditDraft = ::openEditDraft,
                        onDismissDraft = notificationCaptureViewModel::dismissDraft,
                        onDismissAllDrafts = notificationCaptureViewModel::dismissAllDrafts,
                        onMergeTransferPair = ::handleMergeTransferPair,
                    )

                    ValryTab.TRANSACTIONS -> TransactionsScreen(
                        viewModel = transactionsViewModel,
                        onAddFirstTransaction = ::openQuickAddFromCta,
                        onEditTransaction = ::openEditTransaction,
                        onTransactionDeleted = ::showUndoDeleteSnackbar,
                        onOpenTypeSortSheet = { bounds ->
                            val isActive = transactionsState.criteria.typeFilter != null ||
                                transactionsState.criteria.sortOrder != TransactionSortOrder.NEWEST
                            openTransactionModal(
                                mode = TransactionModalSheet.TYPE_SORT,
                                originBounds = bounds,
                                originColor = if (isActive) tonalCtaColor else chipIdleOriginColor,
                            )
                        },
                        onOpenCategorySheet = { bounds ->
                            openTransactionModal(
                                mode = TransactionModalSheet.CATEGORY,
                                originBounds = bounds,
                                originColor = if (transactionsState.criteria.categoryIds.isNotEmpty()) tonalCtaColor else chipIdleOriginColor,
                            )
                        },
                        onOpenPeriodSheet = { bounds ->
                            openTransactionModal(
                                mode = TransactionModalSheet.PERIOD,
                                originBounds = bounds,
                                originColor = if (transactionsState.criteria.period != TransactionPeriodFilter.All) tonalCtaColor else chipIdleOriginColor,
                            )
                        },
                        onOpenWalletSheet = { bounds ->
                            openTransactionModal(
                                mode = TransactionModalSheet.WALLET,
                                originBounds = bounds,
                                originColor = if (transactionsState.criteria.walletIds.isNotEmpty()) tonalCtaColor else chipIdleOriginColor,
                            )
                        },
                        onFloatingSearchVisibleChanged = { visible -> isFloatingSearchVisible = visible },
                        modifier = pageModifier,
                        hideAmounts = prefs.hideWalletBalance,
                        pendingDrafts = notifCaptureState.pendingDrafts,
                        transferPairs = notifCaptureState.transferPairs,
                        onApproveDraft = ::handleApproveDraft,
                        onEditDraft = ::openEditDraft,
                        onDismissDraft = notificationCaptureViewModel::dismissDraft,
                        onDismissAllDrafts = notificationCaptureViewModel::dismissAllDrafts,
                        onMergeTransferPair = ::handleMergeTransferPair,
                    )

                    ValryTab.WALLETS -> WalletScreen(
                        viewModel = walletViewModel,
                        hideBalance = prefs.hideWalletBalance,
                        onToggleHideBalance = preferencesController.onToggleHideWalletBalance,
                        onEditWallet = { wallet, bounds -> openWalletEditor(wallet, bounds, fromFab = false) },
                        onTransferClick = ::openWalletTransfer,
                        onDeleteWalletClick = ::openWalletDelete,
                        onViewWalletTransactions = { walletId ->
                            transactionsViewModel.openWithWalletFilter(walletId)
                            selectedTab = ValryTab.TRANSACTIONS
                        },
                        onShowMessage = ::showInfoSnackbar,
                        modifier = pageModifier,
                    )

                    ValryTab.PLANNING -> PlanningScreen(
                        viewModel = planningViewModel,
                        onEditBudget = { categoryId, initialAmount, existingBudgetId, bounds ->
                            openPlanningSheet(
                                request = PlanningSheetRequest.Budget(
                                    categoryId = categoryId,
                                    initialAmount = initialAmount,
                                    existingBudgetId = existingBudgetId,
                                ),
                                originBounds = bounds,
                            )
                        },
                        onEditBill = { bill, bounds ->
                            openPlanningSheet(
                                request = PlanningSheetRequest.Bill(editingBill = bill),
                                originBounds = bounds,
                            )
                        },
                        onEditGoal = { goal, bounds ->
                            openPlanningSheet(
                                request = PlanningSheetRequest.Goal(editingGoal = goal),
                                originBounds = bounds,
                            )
                        },
                        onDepositGoal = { goal, bounds ->
                            openPlanningSheet(
                                request = PlanningSheetRequest.Deposit(goal = goal),
                                originBounds = bounds,
                            )
                        },
                        onShowMessage = ::showInfoSnackbar,
                        modifier = pageModifier,
                        hideWalletBalance = prefs.hideWalletBalance,
                        onToggleHideBalance = preferencesController.onToggleHideWalletBalance,
                        onOpenSplitBill = { bounds ->
                            splitBillFromTransactionSheet = false
                            splitBillOriginBounds = bounds
                            showSplitBillSheet = true
                        },
                    )

                    ValryTab.SETTINGS -> {
                        val notifSettings = notifCaptureState.settings
                        val notifActive = notifSettings.masterEnabled && notifCaptureState.isSystemAccessGranted
                        val notifSubtitle = when {
                            notifActive -> lang.pick(
                                "Aktif · ${notifSettings.enabledAppsCount} aplikasi dipantau",
                                "Active · ${notifSettings.enabledAppsCount} apps monitored",
                            )
                            notifSettings.masterEnabled && !notifCaptureState.isSystemAccessGranted -> lang.pick(
                                "Perlu izin Akses Notifikasi Android",
                                "Android Notification Access required",
                            )
                            else -> lang.pick(
                                "Nonaktif · Deteksi otomatis lokal (opt-in)",
                                "Off · Local auto-detection (opt-in)",
                            )
                        }
                        SettingsScreen(
                            viewModel = settingsViewModel,
                            preferencesController = preferencesController,
                            onOpenProfileEditor = { bounds -> openSettingsSheet(SettingsModalSheet.PROFILE, bounds) },
                            onOpenAppLock = { bounds -> openSettingsSheet(SettingsModalSheet.APP_LOCK, bounds) },
                            onOpenDailyReminder = { bounds -> openSettingsSheet(SettingsModalSheet.DAILY_REMINDER, bounds) },
                            appLockSettings = appLockSettings,
                            onOpenPlanning = { selectedTab = ValryTab.PLANNING },
                            onOpenAppearanceSettings = { bounds -> openSettingsSheet(SettingsModalSheet.APPEARANCE, bounds) },
                            onOpenLanguageSettings = { bounds -> openSettingsSheet(SettingsModalSheet.LANGUAGE, bounds) },
                            onOpenNotificationCapture = { bounds ->
                                notificationCaptureViewModel.refreshSystemAccess()
                                openSettingsSheet(SettingsModalSheet.NOTIFICATION_CAPTURE, bounds)
                            },
                            onOpenCategories = { bounds ->
                                secondaryOriginBounds = bounds
                                secondaryOriginColor = rowOriginColor
                                secondaryOriginCorner = 24.dp
                                showCategoryManagerSheet = true
                            },
                            onOpenJsonBackup = { bounds ->
                                settingsViewModel.onJsonBackupSheetOpened()
                                openSettingsSheet(SettingsModalSheet.JSON_BACKUP, bounds)
                            },
                            onRequestClearTransactions = { bounds -> openSettingsSheet(SettingsModalSheet.CLEAR_TRANSACTIONS_CONFIRM, bounds) },
                            onOpenUpdatesAndChangelog = { bounds ->
                                settingsViewModel.onUpdateSheetOpened()
                                openSettingsSheet(SettingsModalSheet.UPDATES_AND_CHANGELOG, bounds)
                            },
                            onOpenLegalDocs = { bounds -> openSettingsSheet(SettingsModalSheet.LEGAL_DOCS, bounds) },
                            onRequestSignOut = { bounds -> openSettingsSheet(SettingsModalSheet.SIGN_OUT_CONFIRM, bounds) },
                            onConnectGmailFromGuest = { bounds ->
                                openSettingsSheet(SettingsModalSheet.GUEST_GOOGLE_UPGRADE, bounds)
                            },
                            onReturnToAuthScreen = { authViewModel.openAuthFromGuestMode() },
                            onShowMessage = ::showInfoSnackbar,
                            modifier = pageModifier,
                            notificationCaptureActive = notifActive,
                            notificationCaptureSubtitle = notifSubtitle,
                        )
                    }
                }
            }
        }

        val speedDialScrimAlpha by animateFloatAsState(
            targetValue = if (isTxSpeedDialExpanded && !anySheetOpen) 0.24f else 0f,
            animationSpec = MotionSpecs.gentleSpring(),
            label = "speed_dial_scrim_alpha",
        )
        if (speedDialScrimAlpha > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = speedDialScrimAlpha))
                    .pointerInput(Unit) {
                        detectTapGestures { isTxSpeedDialExpanded = false }
                    },
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    bottom = if (fabConfig.visible) 152.dp else 92.dp,
                    start = 18.dp,
                    end = 18.dp,
                ),
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(18.dp),
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                actionColor = MaterialTheme.colorScheme.inversePrimary,
            )
        }

        GlassBottomDock(
            hazeState = hazeState,
            selectedTab = selectedTab,
            fabConfig = fabConfig,
            isSpeedDialExpanded = isTxSpeedDialExpanded,
            onSelectTab = { tab -> selectedTab = tab },
            onFabClick = ::handleContextualFabClick,
            onSelectQuickTransactionType = ::openQuickAddFromSpeedDial,
            glassIntensity = prefs.glassIntensity,
            fabMorphProgress = {
                maxOf(
                    if (transactionOriginIsFab) transactionSheetProgress else 0f,
                    secondarySheetProgress,
                )
            },
            onFabBoundsChanged = { bounds -> contextualFabBounds.rect = bounds },
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        val currentSearchQuery = transactionsState.criteria.searchQuery
        val hasSearchQuery = currentSearchQuery.isNotBlank()
        val quantizedGlassIntensity = remember(prefs.glassIntensity) {
            (prefs.glassIntensity.coerceIn(0f, 1f) * 100f).roundToInt() / 100f
        }
        val searchGlassSpec = remember(quantizedGlassIntensity, valryColors.isDark) {
            resolveActionGlassSpec(intensity = quantizedGlassIntensity, isDark = valryColors.isDark)
        }
        val searchPillShape = remember {
            ContinuousRoundedCornerShape(
                topStart = 24.dp,
                topEnd = 24.dp,
                bottomEnd = 24.dp,
                bottomStart = 24.dp,
            )
        }
        val searchContainerBase = when {
            hasSearchQuery -> MaterialTheme.colorScheme.secondaryContainer
            valryColors.isDark -> Color(0xFF14161D)
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        }
        val searchTintBase = when {
            hasSearchQuery -> MaterialTheme.colorScheme.secondaryContainer
            valryColors.isDark -> Color(0xFF101218)
            else -> MaterialTheme.colorScheme.surfaceContainerLowest
        }
        val searchGlassStyle = rememberTintedLiquidGlassStyle(
            shape = searchPillShape,
            containerBaseColor = searchContainerBase,
            tintBaseColor = searchTintBase,
            spec = searchGlassSpec,
            isDark = valryColors.isDark,
        )
        val floatingSearchContentColor = if (hasSearchQuery) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        }
        val searchInteractionSource = remember { MutableInteractionSource() }

        AnimatedVisibility(
            visible = selectedTab == ValryTab.TRANSACTIONS &&
                isFloatingSearchVisible &&
                !anySheetOpen &&
                !isTxSpeedDialExpanded,
            enter = fadeIn(MotionSpecs.gentleSpring()) +
                slideInVertically(MotionSpecs.gentleSpring()) { it / 2 },
            exit = fadeOut(MotionSpecs.gentleSpring()) +
                slideOutVertically(MotionSpecs.gentleSpring()) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 90.dp),
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 176.dp)
                    .height(44.dp)
                    .onGloballyPositioned { floatingSearchBounds.rect = it.boundsInRoot() }
                    .hazeGlass(
                        input = backdropInput,
                        style = searchGlassStyle,
                        interactionSource = searchInteractionSource,
                        interactionTransformTarget = GlassTransformTarget.MaterialAndContent,
                        interactionTransformPivot = GlassTransformPivot.Pointer,
                        interactionReducedMotionPolicy = GlassReducedMotionPolicy.System,
                    )
                    .clip(searchPillShape)
                    .focusable(interactionSource = searchInteractionSource)
                    .clickable(
                        interactionSource = searchInteractionSource,
                        indication = null,
                        onClick = {
                            openTransactionModal(
                                mode = TransactionModalSheet.SEARCH,
                                originBounds = floatingSearchBounds.rect,
                                originColor = searchContainerBase,
                                originCorner = 24.dp,
                            )
                        },
                    )
                    .semantics(mergeDescendants = true) {
                        role = Role.Button
                        contentDescription = lang.pick("Cari transaksi", "Search transactions")
                    },
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier.padding(
                        start = 16.dp,
                        end = if (hasSearchQuery) 10.dp else 18.dp,
                        top = 10.dp,
                        bottom = 10.dp,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = floatingSearchContentColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (hasSearchQuery) currentSearchQuery.trim() else "Search",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = floatingSearchContentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (hasSearchQuery) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .clickable { transactionsViewModel.updateSearchQuery("") },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = tr("Hapus pencarian", "Clear search"),
                                tint = floatingSearchContentColor,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }

        FluidMorphSheet(
            visible = showTransactionSheet,
            originBoundsInRoot = transactionOriginBounds ?: contextualFabBounds.rect,
            originContainerColor = if (transactionOriginColor == Color.Unspecified) {
                primaryFabOriginColor
            } else {
                transactionOriginColor
            },
            sheetContainerColor = sheetSurfaceColor,
            showOriginPlusIcon = transactionOriginIsFab,
            originCornerRadius = transactionOriginCorner,
            onDismissRequest = { showTransactionSheet = false },
            onProgressChanged = { transactionSheetProgress = it },
        ) {
            AddEditTransactionSheet(
                viewModel = transactionSheetViewModel,
                onDismiss = { showTransactionSheet = false },
                onOpenCategoryPicker = { originBounds ->
                    txPickerOriginBounds = originBounds
                    txPickerOriginColor = chipIdleOriginColor
                    activeTxPicker = TransactionPickerModal.CATEGORY
                },
                onOpenWalletPicker = { originBounds ->
                    txPickerOriginBounds = originBounds
                    txPickerOriginColor = chipIdleOriginColor
                    activeTxPicker = TransactionPickerModal.WALLET
                },
                onTransactionDeleted = { deleted ->
                    transactionsViewModel.registerDeletedForUndo(deleted)
                    showUndoDeleteSnackbar()
                },
                hideBalance = prefs.hideWalletBalance,
                glassIntensity = quantizedGlassIntensity,
                onOpenSplitBill = { bounds ->
                    splitBillFromTransactionSheet = true
                    splitBillOriginBounds = bounds
                    showSplitBillSheet = true
                },
            )
        }

        FluidMorphSheet(
            visible = showSplitBillSheet,
            originBoundsInRoot = splitBillOriginBounds,
            originContainerColor = tonalCtaColor,
            sheetContainerColor = sheetSurfaceColor,
            originCornerRadius = 18.dp,
            onDismissRequest = { showSplitBillSheet = false },
            onProgressChanged = { splitBillSheetProgress = it },
        ) {
            SplitBillSheet(
                glassIntensity = quantizedGlassIntensity,
                initialTotalAmount = if (splitBillFromTransactionSheet) transactionSheetState.amount else 0L,
                onCopiedSummary = {
                    showInfoSnackbar(
                        lang.pick(
                            "Ringkasan patungan disalin ke clipboard",
                            "Split bill summary copied to clipboard",
                        ),
                    )
                },
                onApplyMyShare = { myShare, note ->
                    showSplitBillSheet = false
                    if (splitBillFromTransactionSheet) {
                        transactionSheetViewModel.applyPrefill(myShare, note)
                    } else {
                        transactionSheetViewModel.startNew(defaultType = TransactionType.EXPENSE)
                        transactionSheetViewModel.applyPrefill(myShare, note)
                        transactionOriginBounds = splitBillOriginBounds
                        transactionOriginColor = primaryFabOriginColor
                        transactionOriginCorner = 24.dp
                        transactionOriginIsFab = false
                        showTransactionSheet = true
                    }
                },
            )
        }

        FluidMorphSheet(
            visible = activeTxPicker != null,
            originBoundsInRoot = txPickerOriginBounds,
            originContainerColor = if (txPickerOriginColor == Color.Unspecified) {
                chipIdleOriginColor
            } else {
                txPickerOriginColor
            },
            sheetContainerColor = sheetSurfaceColor,
            originCornerRadius = 18.dp,
            onDismissRequest = { activeTxPicker = null },
            onProgressChanged = { txPickerProgress = it },
        ) {
            when (lastTxPicker) {
                TransactionPickerModal.CATEGORY -> {
                    val tertiaryOriginColor = MaterialTheme.colorScheme.tertiaryContainer
                    TransactionCategoryPickerSheet(
                        categories = transactionSheetState.allActiveCategories,
                        currentType = transactionSheetState.type,
                        selectedCategoryId = transactionSheetState.selectedCategoryId,
                        onSelectCategory = { pickedCategory ->
                            transactionSheetViewModel.selectCategoryWithType(pickedCategory)
                            activeTxPicker = null
                        },
                        onCreateCategory = { type, bounds ->
                            activeTxPicker = null
                            categoryOriginBounds = bounds
                            categoryOriginColor = tertiaryOriginColor
                            categoryOriginCorner = 100.dp
                            categoryEditorRequest = CategoryEditorRequest(
                                editingCategory = null,
                                initialType = type,
                                linkToTransactionSheet = true,
                            )
                        },
                    )
                }
                TransactionPickerModal.WALLET -> {
                    val walletBalances = remember(walletState.walletSummaries) {
                        walletState.walletSummaries.associate { it.wallet.id to it.currentBalance }
                    }
                    TransactionWalletPickerSheet(
                        wallets = transactionSheetState.wallets,
                        walletBalances = walletBalances,
                        hideBalance = prefs.hideWalletBalance,
                        selectedWalletId = transactionSheetState.selectedWalletId,
                        onSelectWallet = { walletId ->
                            transactionSheetViewModel.selectWallet(walletId)
                            activeTxPicker = null
                        },
                        expenseAmountForGuard = if (transactionSheetState.type == TransactionType.EXPENSE) {
                            transactionSheetState.amount
                        } else {
                            0L
                        },
                    )
                }
                null -> Unit
            }
        }

        FluidMorphSheet(
            visible = walletEditorRequest != null,
            originBoundsInRoot = secondaryOriginBounds ?: contextualFabBounds.rect,
            originContainerColor = if (secondaryOriginColor == Color.Unspecified) {
                primaryFabOriginColor
            } else {
                secondaryOriginColor
            },
            sheetContainerColor = sheetSurfaceColor,
            originCornerRadius = secondaryOriginCorner,
            onDismissRequest = {
                activeWalletPicker = null
                walletEditorRequest = null
            },
            onProgressChanged = { secondarySheetProgress = maxOf(it, walletPickerProgress) },
        ) {
            lastWalletEditorRequest?.let { req ->
                WalletEditorSheet(
                    editingWallet = req.editingWallet,
                    editingSummary = req.editingWallet?.let { w ->
                        walletState.walletSummaries.firstOrNull { it.wallet.id == w.id }
                    },
                    selectedColorKey = walletEditorColorKey,
                    selectedIconKey = walletEditorIconKey,
                    hideBalance = prefs.hideWalletBalance,
                    glassIntensity = quantizedGlassIntensity,
                    onOpenColorPicker = { bounds ->
                        walletPickerOriginBounds = bounds
                        activeWalletPicker = WalletStylePickerModal.COLOR
                    },
                    onOpenIconPicker = { bounds ->
                        walletPickerOriginBounds = bounds
                        activeWalletPicker = WalletStylePickerModal.ICON
                    },
                    onSave = { name, iconKey, colorKey, initialBalance ->
                        walletViewModel.saveWallet(
                            editingWallet = req.editingWallet,
                            name = name,
                            iconKey = iconKey,
                            colorKey = colorKey,
                            initialBalance = initialBalance,
                            onSaved = {
                                activeWalletPicker = null
                                walletEditorRequest = null
                                showInfoSnackbar(
                                    if (req.editingWallet == null) {
                                        lang.pick("Dompet \"$name\" ditambahkan", "Wallet \"$name\" added")
                                    } else {
                                        lang.pick("Dompet \"$name\" diperbarui", "Wallet \"$name\" updated")
                                    },
                                )
                            },
                            onRejected = { check ->
                                showInfoSnackbar(
                                    formatInsufficientBalanceMessage(
                                        check = check,
                                        isEnglish = lang == ValryLanguage.ENGLISH,
                                    ),
                                )
                            },
                        )
                    },
                )
            }
        }

        FluidMorphSheet(
            visible = activeWalletPicker != null,
            originBoundsInRoot = walletPickerOriginBounds,
            originContainerColor = chipIdleOriginColor,
            sheetContainerColor = sheetSurfaceColor,
            originCornerRadius = 18.dp,
            onDismissRequest = { activeWalletPicker = null },
            onProgressChanged = { walletPickerProgress = it },
        ) {
            when (lastWalletPicker) {
                WalletStylePickerModal.COLOR -> WalletColorPickerSheet(
                    selectedColorKey = walletEditorColorKey,
                    onSelectColor = { nextColor ->
                        walletEditorColorKey = nextColor
                        activeWalletPicker = null
                    },
                )
                WalletStylePickerModal.ICON -> WalletIconPickerSheet(
                    selectedIconKey = walletEditorIconKey,
                    selectedColorKey = walletEditorColorKey,
                    onSelectIcon = { nextIcon ->
                        walletEditorIconKey = nextIcon
                        activeWalletPicker = null
                    },
                )
                null -> Unit
            }
        }

        FluidMorphSheet(
            visible = walletTransferRequest != null,
            originBoundsInRoot = secondaryOriginBounds,
            originContainerColor = if (secondaryOriginColor == Color.Unspecified) tonalCtaColor else secondaryOriginColor,
            sheetContainerColor = sheetSurfaceColor,
            originCornerRadius = secondaryOriginCorner,
            onDismissRequest = { walletTransferRequest = null },
            onProgressChanged = { secondarySheetProgress = it },
        ) {
            val activeWallets = walletState.walletSummaries.map { it.wallet }
            lastWalletTransferRequest?.let { req ->
                WalletTransferSheet(
                    wallets = activeWallets,
                    initialFromWallet = req.initialFromWallet,
                    walletSummaries = walletState.walletSummaries,
                    savedTransferFees = walletState.savedTransferFees,
                    initialToWalletId = req.initialToWalletId,
                    initialAmount = req.initialAmount,
                    initialAdminFee = req.initialAdminFee,
                    initialFeeMode = req.initialFeeMode,
                    initialNote = req.initialNote,
                    hideBalance = prefs.hideWalletBalance,
                    glassIntensity = quantizedGlassIntensity,
                    onConfirmTransfer = { fromWallet, toWallet, amount, adminFee, feeMode, rememberFeePreference, note, epochDay ->
                        walletViewModel.transferBetweenWallets(
                            fromWallet = fromWallet,
                            toWallet = toWallet,
                            amount = amount,
                            note = note,
                            epochDay = epochDay,
                            adminFee = adminFee,
                            feeMode = feeMode,
                            rememberFeePreference = rememberFeePreference,
                            onSuccess = {
                                req.linkedDraftPairIds?.let { (outId, inId) ->
                                    notificationCaptureViewModel.markTransferPairMerged(outId, inId)
                                }
                                walletTransferRequest = null
                                val feeSuffixId = if (adminFee > 0L) {
                                    " (admin ${CurrencyFormatter.formatRupiah(adminFee)})"
                                } else {
                                    ""
                                }
                                val feeSuffixEn = if (adminFee > 0L) {
                                    " (${CurrencyFormatter.formatRupiah(adminFee)} fee)"
                                } else {
                                    ""
                                }
                                showInfoSnackbar(
                                    lang.pick(
                                        "Transfer dari ${fromWallet.name} ke ${toWallet.name}$feeSuffixId dicatat",
                                        "Transfer from ${fromWallet.name} to ${toWallet.name}$feeSuffixEn recorded",
                                    ),
                                )
                            },
                            onRejected = { check ->
                                showInfoSnackbar(
                                    formatInsufficientBalanceMessage(
                                        check = check,
                                        isEnglish = lang == ValryLanguage.ENGLISH,
                                    ),
                                )
                            },
                        )
                    },
                )
            }
        }

        FluidMorphSheet(
            visible = walletDeleteRequest != null,
            originBoundsInRoot = secondaryOriginBounds,
            originContainerColor = if (secondaryOriginColor == Color.Unspecified) rowOriginColor else secondaryOriginColor,
            sheetContainerColor = sheetSurfaceColor,
            originCornerRadius = secondaryOriginCorner,
            onDismissRequest = { walletDeleteRequest = null },
            onProgressChanged = { secondarySheetProgress = it },
        ) {
            lastWalletDeleteRequest?.let { req ->
                val liveSummary = walletState.walletSummaries.firstOrNull {
                    it.wallet.id == req.initialSummary.wallet.id
                } ?: req.initialSummary
                WalletDeleteSheet(
                    targetSummary = liveSummary,
                    activeSummaries = walletState.walletSummaries,
                    hideBalance = prefs.hideWalletBalance,
                    onTransferAndArchive = { toWallet, amount, note, epochDay ->
                        walletViewModel.transferAndArchiveWallet(
                            fromWallet = liveSummary.wallet,
                            toWallet = toWallet,
                            amount = amount,
                            note = note,
                            epochDay = epochDay,
                            language = lang,
                            hideBalance = prefs.hideWalletBalance,
                            onSuccess = { walletDeleteRequest = null },
                            onRejected = { check ->
                                showInfoSnackbar(
                                    formatInsufficientBalanceMessage(
                                        check = check,
                                        isEnglish = lang == ValryLanguage.ENGLISH,
                                    ),
                                )
                            },
                            onMessage = ::showInfoSnackbar,
                        )
                    },
                    onArchiveOrDeleteDirect = { forceArchive ->
                        walletViewModel.deleteOrArchiveWallet(
                            wallet = liveSummary.wallet,
                            language = lang,
                            forceArchive = forceArchive,
                            onCompleted = { walletDeleteRequest = null },
                            onMessage = ::showInfoSnackbar,
                        )
                    },
                    onCancel = { walletDeleteRequest = null },
                )
            }
        }

        FluidMorphSheet(
            visible = planningSheetRequest != null,
            originBoundsInRoot = secondaryOriginBounds ?: contextualFabBounds.rect,
            originContainerColor = if (secondaryOriginColor == Color.Unspecified) {
                primaryFabOriginColor
            } else {
                secondaryOriginColor
            },
            sheetContainerColor = sheetSurfaceColor,
            originCornerRadius = secondaryOriginCorner,
            onDismissRequest = {
                activePlanningPicker = null
                planningSheetRequest = null
            },
            onProgressChanged = { secondarySheetProgress = maxOf(it, planningPickerProgress) },
        ) {
            when (val req = lastPlanningSheetRequest) {
                is PlanningSheetRequest.Budget -> BudgetEditorSheet(
                    monthLabel = DateRangeHelper.formatMonthYear(planningState.selectedMonth, lang),
                    expenseCategories = planningState.expenseCategories,
                    selectedCategoryId = req.categoryId,
                    initialAmount = req.initialAmount,
                    existingBudgetId = req.existingBudgetId,
                    glassIntensity = quantizedGlassIntensity,
                    onOpenScopePicker = { bounds ->
                        planningPickerOriginBounds = bounds
                        activePlanningPicker = PlanningSubPickerModal.BUDGET_SCOPE
                    },
                    onSave = { categoryId, limit ->
                        planningViewModel.saveBudget(
                            categoryId = categoryId,
                            limitAmount = limit,
                            onSaved = {
                                activePlanningPicker = null
                                planningSheetRequest = null
                                showInfoSnackbar(lang.pick("Anggaran disimpan", "Budget saved"))
                            },
                        )
                    },
                    onDelete = { budgetId ->
                        planningViewModel.deleteBudget(budgetId)
                        activePlanningPicker = null
                        planningSheetRequest = null
                        showInfoSnackbar(lang.pick("Anggaran dihapus", "Budget deleted"))
                    },
                )
                is PlanningSheetRequest.Bill -> BillEditorSheet(
                    editingBill = req.editingBill,
                    expenseCategories = planningState.expenseCategories,
                    selectedCategoryId = billEditorCategoryId,
                    glassIntensity = quantizedGlassIntensity,
                    onOpenCategoryPicker = { bounds ->
                        planningPickerOriginBounds = bounds
                        activePlanningPicker = PlanningSubPickerModal.BILL_CATEGORY
                    },
                    onSave = { title, amount, categoryId, dueEpochDay, recurrence, reminderDaysBefore ->
                        planningViewModel.saveBill(
                            editingBill = req.editingBill,
                            title = title,
                            amount = amount,
                            categoryId = categoryId,
                            dueEpochDay = dueEpochDay,
                            recurrence = recurrence,
                            reminderDaysBefore = reminderDaysBefore,
                            onSaved = {
                                activePlanningPicker = null
                                planningSheetRequest = null
                                showInfoSnackbar(lang.pick("Tagihan disimpan", "Bill saved"))
                            },
                        )
                    },
                    onDelete = { billId ->
                        planningViewModel.deleteBill(billId)
                        activePlanningPicker = null
                        planningSheetRequest = null
                        showInfoSnackbar(lang.pick("Tagihan dihapus", "Bill deleted"))
                    },
                )
                is PlanningSheetRequest.Goal -> GoalEditorSheet(
                    editingGoal = req.editingGoal,
                    selectedColorKey = goalEditorColorKey,
                    selectedIconKey = goalEditorIconKey,
                    glassIntensity = quantizedGlassIntensity,
                    onOpenColorPicker = { bounds ->
                        planningPickerOriginBounds = bounds
                        activePlanningPicker = PlanningSubPickerModal.GOAL_COLOR
                    },
                    onOpenIconPicker = { bounds ->
                        planningPickerOriginBounds = bounds
                        activePlanningPicker = PlanningSubPickerModal.GOAL_ICON
                    },
                    onSave = { title, target, current, iconKey, colorKey ->
                        planningViewModel.saveGoal(
                            editingGoal = req.editingGoal,
                            title = title,
                            targetAmount = target,
                            currentAmount = current,
                            iconKey = iconKey,
                            colorKey = colorKey,
                            targetEpochDay = null,
                            onSaved = {
                                activePlanningPicker = null
                                planningSheetRequest = null
                                showInfoSnackbar(lang.pick("Tujuan tabungan disimpan", "Saving goal saved"))
                            },
                        )
                    },
                    onDelete = { goalId ->
                        planningViewModel.deleteGoal(goalId)
                        activePlanningPicker = null
                        planningSheetRequest = null
                        showInfoSnackbar(lang.pick("Tujuan dihapus", "Goal deleted"))
                    },
                )
                is PlanningSheetRequest.Deposit -> GoalDepositSheet(
                    goal = req.goal,
                    glassIntensity = quantizedGlassIntensity,
                    onConfirmDeposit = { added ->
                        planningViewModel.addGoalDeposit(
                            goalId = req.goal.id,
                            amount = added,
                            onSuccess = {
                                activePlanningPicker = null
                                planningSheetRequest = null
                                showInfoSnackbar(
                                    lang.pick(
                                        "Dana ditambahkan ke \"${req.goal.title}\"",
                                        "Added deposit to \"${req.goal.title}\"",
                                    ),
                                )
                            },
                        )
                    },
                )
                null -> Unit
            }
        }

        FluidMorphSheet(
            visible = activePlanningPicker != null,
            originBoundsInRoot = planningPickerOriginBounds,
            originContainerColor = chipIdleOriginColor,
            sheetContainerColor = sheetSurfaceColor,
            originCornerRadius = 18.dp,
            onDismissRequest = { activePlanningPicker = null },
            onProgressChanged = { planningPickerProgress = it },
        ) {
            when (lastPlanningPicker) {
                PlanningSubPickerModal.BUDGET_SCOPE -> {
                    val activeBudgetReq = planningSheetRequest as? PlanningSheetRequest.Budget
                    BudgetScopePickerSheet(
                        expenseCategories = planningState.expenseCategories,
                        selectedCategoryId = activeBudgetReq?.categoryId,
                        onSelectCategoryId = { nextCatId ->
                            val existingBudget = if (nextCatId == null) {
                                null
                            } else {
                                planningState.budgetOverview.categoryBudgets.firstOrNull { it.category?.id == nextCatId }
                            }
                            val nextAmount = if (nextCatId == null) {
                                planningState.budgetOverview.overallLimitAmount ?: 0L
                            } else {
                                existingBudget?.limitAmount ?: 0L
                            }
                            val nextExistingId = if (nextCatId == null) {
                                planningState.budgetOverview.overallLimitId
                            } else {
                                existingBudget?.id
                            }
                            planningSheetRequest = PlanningSheetRequest.Budget(
                                categoryId = nextCatId,
                                initialAmount = nextAmount,
                                existingBudgetId = nextExistingId,
                            )
                            activePlanningPicker = null
                        },
                    )
                }
                PlanningSubPickerModal.BILL_CATEGORY -> PlanningCategoryPickerSheet(
                    expenseCategories = planningState.expenseCategories,
                    selectedCategoryId = billEditorCategoryId,
                    onSelectCategoryId = { nextCatId ->
                        billEditorCategoryId = nextCatId
                        activePlanningPicker = null
                    },
                )
                PlanningSubPickerModal.GOAL_COLOR -> GoalColorPickerSheet(
                    selectedColorKey = goalEditorColorKey,
                    onSelectColorKey = { nextColor ->
                        goalEditorColorKey = nextColor
                        activePlanningPicker = null
                    },
                )
                PlanningSubPickerModal.GOAL_ICON -> GoalIconPickerSheet(
                    selectedColorKey = goalEditorColorKey,
                    selectedIconKey = goalEditorIconKey,
                    onSelectIconKey = { nextIcon ->
                        goalEditorIconKey = nextIcon
                        activePlanningPicker = null
                    },
                )
                null -> Unit
            }
        }

        FluidMorphSheet(
            visible = showCategoryManagerSheet,
            originBoundsInRoot = secondaryOriginBounds,
            originContainerColor = if (secondaryOriginColor == Color.Unspecified) rowOriginColor else secondaryOriginColor,
            sheetContainerColor = sheetSurfaceColor,
            originCornerRadius = secondaryOriginCorner,
            onDismissRequest = { showCategoryManagerSheet = false },
            onProgressChanged = { tertiarySheetProgress = it },
        ) {
            CategoryManageScreen(
                viewModel = categoryViewModel,
                onCreateCategoryClick = { type, originBounds ->
                    categoryOriginBounds = originBounds
                    categoryOriginColor = primaryCtaColor
                    categoryOriginCorner = 22.dp
                    categoryEditorRequest = CategoryEditorRequest(
                        editingCategory = null,
                        initialType = type,
                        linkToTransactionSheet = false,
                    )
                },
                onEditCategoryClick = { cat, originBounds ->
                    categoryOriginBounds = originBounds
                    categoryOriginColor = rowOriginColor
                    categoryOriginCorner = 22.dp
                    categoryEditorRequest = CategoryEditorRequest(
                        editingCategory = cat,
                        initialType = cat.type,
                        linkToTransactionSheet = false,
                    )
                },
                onShowMessage = ::showInfoSnackbar,
                onClose = { showCategoryManagerSheet = false },
                modifier = Modifier.heightIn(max = 640.dp),
            )
        }

        FluidMorphSheet(
            visible = activeSettingsModal != null,
            originBoundsInRoot = secondaryOriginBounds,
            originContainerColor = if (secondaryOriginColor == Color.Unspecified) rowOriginColor else secondaryOriginColor,
            sheetContainerColor = sheetSurfaceColor,
            originCornerRadius = secondaryOriginCorner,
            onDismissRequest = {
                if (!isClearingTransactions && !authUiState.isLoading) {
                    activeSettingsModal = null
                }
            },
            onProgressChanged = { secondarySheetProgress = it },
        ) {
            when (lastSettingsModal) {
                SettingsModalSheet.PROFILE -> ProfileEditorSheet(
                    currentDisplayName = prefs.displayName,
                    googleDefaultNickname = prefs.googleDefaultNickname,
                    email = prefs.accountEmail,
                    photoUrl = prefs.photoUrl,
                    onSaveDisplayName = { newName ->
                        authViewModel.updateProfileDisplayName(newName, preferencesController)
                        activeSettingsModal = null
                        showInfoSnackbar(lang.pick("Profil diperbarui", "Profile updated"))
                    },
                )
                SettingsModalSheet.APPEARANCE -> AppearanceSettingsSheet(
                    preferencesController = preferencesController,
                    onShowMessage = ::showInfoSnackbar,
                    onClose = { activeSettingsModal = null },
                )
                SettingsModalSheet.LANGUAGE -> LanguageSettingsSheet(
                    currentLanguage = prefs.language,
                    onSelectLanguage = { selectedLang ->
                        preferencesController.onSelectLanguage(selectedLang)
                    },
                    onClose = { activeSettingsModal = null },
                )
                SettingsModalSheet.APP_LOCK -> AppLockSettingsSheet(
                    settings = appLockSettings,
                    biometricAvailable = AppLockBiometricHelper.canUseBiometric(context),
                    onVerifyPin = { pin -> appLockViewModel.verifyPin(pin) },
                    onSavePin = { pin, enableBio -> appLockViewModel.setupOrUpdatePin(pin, enableBio) },
                    onToggleBiometric = { enabled -> appLockViewModel.setBiometricEnabled(enabled) },
                    onSelectTimeout = { timeout -> appLockViewModel.setTimeout(timeout) },
                    onDisableLock = { appLockViewModel.disableLockAndClearPin() },
                    onShowMessage = ::showInfoSnackbar,
                    onClose = { activeSettingsModal = null },
                )
                SettingsModalSheet.DAILY_REMINDER -> DailyReminderSheet(
                    enabled = prefs.dailyReminderEnabled,
                    hour = prefs.dailyReminderHour,
                    minute = prefs.dailyReminderMinute,
                    onSaveReminder = { enabled, hour, minute ->
                        preferencesController.onUpdateDailyReminder(enabled, hour, minute)
                        DailyReminderScheduler.scheduleOrCancel(context, enabled, hour, minute)
                        activeSettingsModal = null
                        showInfoSnackbar(
                            if (enabled) {
                                lang.pick(
                                    "Pengingat harian dijadwalkan pukul %02d:%02d".format(hour, minute),
                                    "Daily reminder scheduled at %02d:%02d".format(hour, minute),
                                )
                            } else {
                                lang.pick("Pengingat harian dimatikan", "Daily reminder turned off")
                            },
                        )
                    },
                    onClose = { activeSettingsModal = null },
                )
                SettingsModalSheet.NOTIFICATION_CAPTURE -> NotificationCaptureSheet(
                    state = notifCaptureState,
                    onAcceptDisclosureAndEnable = {
                        notificationCaptureViewModel.acceptDisclosureAndEnable()
                        showInfoSnackbar(
                            lang.pick(
                                "Pengungkapan diterima. Beri izin Akses Notifikasi Android untuk mulai memantau.",
                                "Notice accepted. Grant Android Notification Access to begin monitoring.",
                            ),
                        )
                    },
                    onToggleMaster = notificationCaptureViewModel::setMasterEnabled,
                    onToggleApp = notificationCaptureViewModel::toggleApp,
                    onSelectAppWallet = notificationCaptureViewModel::setAppWallet,
                    onToggleAppAutoSave = notificationCaptureViewModel::setAppAutoSave,
                    onRunSimulationSingle = {
                        notificationCaptureViewModel.runSimulationSingle { posted ->
                            showInfoSnackbar(
                                if (posted) {
                                    lang.pick(
                                        "Notifikasi simulasi QRIS dikirim & masuk Draft",
                                        "Sample QRIS notification sent & queued as Draft",
                                    )
                                } else {
                                    lang.pick(
                                        "Draft simulasi QRIS ditambahkan di Beranda & Transaksi",
                                        "Sample QRIS draft added to Home & Transactions",
                                    )
                                },
                            )
                        }
                    },
                    onRunSimulationTransferPair = {
                        notificationCaptureViewModel.runSimulationTransferPair { posted ->
                            showInfoSnackbar(
                                if (posted) {
                                    lang.pick(
                                        "Simulasi transfer BCA ke GoPay dikirim & siap digabung",
                                        "Sample BCA to GoPay transfer sent & ready to merge",
                                    )
                                } else {
                                    lang.pick(
                                        "Dua draft transfer ditambahkan di Beranda & Transaksi",
                                        "Two transfer drafts added to Home & Transactions",
                                    )
                                },
                            )
                        }
                    },
                    onShowMessage = ::showInfoSnackbar,
                    onClose = { activeSettingsModal = null },
                )
                SettingsModalSheet.JSON_BACKUP -> {
                    val authProfile = (authStage as? AuthStage.Authenticated)?.profile
                    val isLocalGuest = (authStage as? AuthStage.Authenticated)?.isLocalOfflineGuest == true
                    val effectiveEmail = authProfile?.email?.ifBlank { prefs.accountEmail } ?: prefs.accountEmail
                    val isSignedInToCloud = !isLocalGuest && effectiveEmail.isNotBlank()
                    JsonBackupSheet(
                        backupState = settingsBackupState,
                        localSummary = localBackupSummary,
                        autoBackupSettings = autoBackupSettings,
                        encryptionSettings = backupEncryptionSettings,
                        requireBiometricForKeyReveal = appLockSettings.enabled && appLockSettings.biometricEnabled,
                        isRunningAutoBackup = isRunningAutoBackup,
                        isSignedInToCloud = isSignedInToCloud,
                        onExportBackupJson = settingsViewModel::exportBackupJson,
                        onExportTransactionsCsv = settingsViewModel::exportTransactionsCsv,
                        onBackupFileLoaded = settingsViewModel::loadBackupPreview,
                        onSubmitRecoveryKey = settingsViewModel::decryptAndPreviewBackup,
                        onBackupFileError = settingsViewModel::reportBackupError,
                        onConfirmRestore = settingsViewModel::confirmRestoreBackup,
                        onGenerateRecoveryKey = settingsViewModel::generateCandidateRecoveryKey,
                        onEnableOrRotateEncryption = settingsViewModel::enableOrRotateBackupEncryption,
                        onDisableEncryption = settingsViewModel::disableBackupEncryption,
                        onReadActiveRecoveryKey = settingsViewModel::readActiveRecoveryKey,
                        onToggleAutoBackup = settingsViewModel::setAutoBackupEnabled,
                        onSelectAutoBackupFrequency = settingsViewModel::setAutoBackupFrequency,
                        onAutoBackupFolderPicked = { uri ->
                            settingsViewModel.onAutoBackupFolderPicked(uri) { result ->
                                showInfoSnackbar(
                                    if (result.isSuccess) {
                                        lang.pick(
                                            "Auto-backup aktif & cadangan pertama berhasil disimpan",
                                            "Auto-backup enabled & first snapshot saved",
                                        )
                                    } else {
                                        result.exceptionOrNull()?.message ?: lang.pick(
                                            "Gagal menyimpan backup ke folder yang dipilih",
                                            "Failed to save backup to selected folder",
                                        )
                                    },
                                )
                            }
                        },
                        onRunAutoBackupNow = {
                            settingsViewModel.runAutoBackupNow { result ->
                                showInfoSnackbar(
                                    if (result.isSuccess) {
                                        lang.pick(
                                            "Backup otomatis berhasil diperbarui",
                                            "Auto-backup updated successfully",
                                        )
                                    } else {
                                        result.exceptionOrNull()?.message ?: lang.pick(
                                            "Gagal memperbarui backup otomatis",
                                            "Failed to update auto-backup",
                                        )
                                    },
                                )
                            }
                        },
                        onResetState = settingsViewModel::resetBackupState,
                        onShowMessage = ::showInfoSnackbar,
                        onClose = { activeSettingsModal = null },
                    )
                }
                SettingsModalSheet.CLEAR_TRANSACTIONS_CONFIRM -> {
                    val authProfile = (authStage as? AuthStage.Authenticated)?.profile
                    val isLocalGuest = (authStage as? AuthStage.Authenticated)?.isLocalOfflineGuest == true
                    val effectiveEmail = authProfile?.email?.ifBlank { prefs.accountEmail } ?: prefs.accountEmail
                    val isSignedInToCloud = !isLocalGuest && effectiveEmail.isNotBlank()
                    ClearTransactionsConfirmSheet(
                        transactionCount = meSnapshot.totalTransactionsCount,
                        accountEmail = effectiveEmail,
                        isSignedInToCloud = isSignedInToCloud,
                        isClearing = isClearingTransactions,
                        onConfirmClear = {
                            settingsViewModel.clearAllTransactions(
                                onCleared = { count ->
                                    activeSettingsModal = null
                                    showInfoSnackbar(
                                        lang.pick(
                                            "$count data transaksi berhasil dihapus",
                                            "$count transactions cleared",
                                        ),
                                    )
                                },
                                onError = {
                                    showInfoSnackbar(
                                        lang.pick(
                                            "Gagal menghapus data transaksi. Coba lagi.",
                                            "Failed to clear transaction data. Please try again.",
                                        ),
                                    )
                                },
                            )
                        },
                        onCancel = {
                            if (!isClearingTransactions) {
                                activeSettingsModal = null
                            }
                        },
                    )
                }
                SettingsModalSheet.UPDATES_AND_CHANGELOG -> UpdatesAndChangelogSheet(
                    updateState = settingsUpdateState,
                    onCheckUpdates = { settingsViewModel.checkForUpdates(forceNotify = true) },
                    onDownloadUpdate = settingsViewModel::downloadUpdate,
                    onCancelDownload = settingsViewModel::cancelDownload,
                    onClose = { activeSettingsModal = null },
                )
                SettingsModalSheet.LEGAL_DOCS -> LegalDocumentSheet(
                    documentType = LegalDocumentType.TERMS_OF_USE,
                    onClose = { activeSettingsModal = null },
                )
                SettingsModalSheet.SIGN_OUT_CONFIRM -> SignOutConfirmSheet(
                    email = prefs.accountEmail,
                    pendingSyncCount = cloudSyncState.pendingCount,
                    onConfirmSignOut = {
                        activeSettingsModal = null
                        authViewModel.signOut(context.findHostActivity(), preferencesController)
                    },
                    onCancel = { activeSettingsModal = null },
                )
                SettingsModalSheet.GUEST_GOOGLE_UPGRADE -> GuestGoogleUpgradeSheet(
                    summary = guestDataSummary,
                    selectedMode = guestUpgradeAuthMode,
                    allowModeSwitch = true,
                    isLoading = authUiState.isLoading,
                    error = authUiState.error,
                    onModeChange = { nextMode ->
                        guestUpgradeAuthMode = nextMode
                        authViewModel.clearError()
                    },
                    onConnectGoogle = { effectiveMode, choice ->
                        guestUpgradeAuthMode = effectiveMode
                        guestUpgradeChoice = choice
                        triggerGuestUpgradePicker()
                    },
                    onCancel = {
                        if (!authUiState.isLoading) {
                            activeSettingsModal = null
                        }
                    },
                )
                null -> Unit
            }
        }

        FluidMorphSheet(
            visible = categoryEditorRequest != null,
            originBoundsInRoot = categoryOriginBounds,
            originContainerColor = if (categoryOriginColor == Color.Unspecified) {
                primaryCtaColor
            } else {
                categoryOriginColor
            },
            sheetContainerColor = sheetSurfaceColor,
            showOriginPlusIcon = false,
            originCornerRadius = categoryOriginCorner,
            onDismissRequest = { categoryEditorRequest = null },
            onProgressChanged = { categorySheetProgress = it },
        ) {
            lastCategoryEditorRequest?.let { request ->
                CategoryEditorSheet(
                    editingCategory = request.editingCategory,
                    initialType = request.initialType,
                    lockType = request.linkToTransactionSheet,
                    onDismiss = { categoryEditorRequest = null },
                    onSave = { name, type, iconKey, colorKey ->
                        categoryViewModel.saveCategory(
                            editingCategory = request.editingCategory,
                            name = name,
                            type = type,
                            iconKey = iconKey,
                            colorKey = colorKey,
                            onSaved = { savedId, savedType ->
                                if (request.linkToTransactionSheet) {
                                    transactionSheetViewModel.onCategoryCreatedInline(savedId, savedType)
                                }
                                categoryEditorRequest = null
                            },
                        )
                    },
                )
            }
        }

        FluidMorphSheet(
            visible = activeTransactionModal != null,
            originBoundsInRoot = transactionModalOriginBounds,
            originContainerColor = if (transactionModalOriginColor == Color.Unspecified) {
                rowOriginColor
            } else {
                transactionModalOriginColor
            },
            sheetContainerColor = sheetSurfaceColor,
            originCornerRadius = transactionModalOriginCorner,
            onDismissRequest = { activeTransactionModal = null },
            onProgressChanged = { transactionModalProgress = it },
        ) {
            when (lastTransactionModal) {
                TransactionModalSheet.TYPE_SORT -> TransactionTypeSortSheet(
                    initialType = transactionsState.criteria.typeFilter,
                    initialSortOrder = transactionsState.criteria.sortOrder,
                    sessionKey = transactionModalSession,
                    onApply = { typeFilter, sortOrder ->
                        transactionsViewModel.applyTypeAndSort(typeFilter, sortOrder)
                        activeTransactionModal = null
                    },
                )
                TransactionModalSheet.CATEGORY -> TransactionCategoryFilterSheet(
                    categories = transactionsState.categories,
                    initialCategoryIds = transactionsState.criteria.categoryIds,
                    sessionKey = transactionModalSession,
                    onApply = { categoryIds ->
                        transactionsViewModel.applyCategoryFilter(categoryIds)
                        activeTransactionModal = null
                    },
                )
                TransactionModalSheet.PERIOD -> TransactionPeriodFilterSheet(
                    initialPeriod = transactionsState.criteria.period,
                    sessionKey = transactionModalSession,
                    onApply = { period ->
                        transactionsViewModel.applyPeriodFilter(period)
                        activeTransactionModal = null
                    },
                )
                TransactionModalSheet.WALLET -> TransactionWalletFilterSheet(
                    wallets = transactionsState.wallets,
                    initialWalletIds = transactionsState.criteria.walletIds,
                    sessionKey = transactionModalSession,
                    onApply = { walletIds ->
                        transactionsViewModel.applyWalletFilter(walletIds)
                        activeTransactionModal = null
                    },
                )
                TransactionModalSheet.SEARCH -> TransactionSearchSheet(
                    query = transactionsState.criteria.searchQuery,
                    matchCount = transactionsState.filteredCount,
                    categories = transactionsState.categories,
                    wallets = transactionsState.wallets,
                    sessionKey = transactionModalSession,
                    onQueryChange = transactionsViewModel::updateSearchQuery,
                    onClose = { activeTransactionModal = null },
                )
                null -> Unit
            }
        }

        FluidMorphSheet(
            visible = showGeminiInsightsSheet,
            originBoundsInRoot = geminiOriginBounds,
            originContainerColor = primaryFabOriginColor,
            sheetContainerColor = sheetSurfaceColor,
            originCornerRadius = 20.dp,
            onDismissRequest = { showGeminiInsightsSheet = false },
            onProgressChanged = { geminiSheetProgress = it },
        ) {
            DeepGeminiAnalysisSheet(
                uiState = geminiAnalysisState,
                snapshot = activeAdvisorSnapshot,
                hideAmounts = prefs.hideWalletBalance,
                onToggleHideAmounts = {
                    preferencesController.onToggleHideWalletBalance(!prefs.hideWalletBalance)
                },
                onSelectLens = { selectedLens ->
                    homeViewModel.selectGeminiLens(
                        lens = selectedLens,
                        displayName = prefs.displayName,
                        language = lang,
                        localizedPeriodLabel = homePeriodLabel,
                    )
                },
                onRefresh = {
                    homeViewModel.requestGeminiAnalysis(
                        displayName = prefs.displayName,
                        language = lang,
                        localizedPeriodLabel = homePeriodLabel,
                        forceRefresh = true,
                    )
                },
                onOpenPlanning = {
                    showGeminiInsightsSheet = false
                    selectedTab = ValryTab.PLANNING
                },
                onClose = { showGeminiInsightsSheet = false },
            )
        }
    }
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}
