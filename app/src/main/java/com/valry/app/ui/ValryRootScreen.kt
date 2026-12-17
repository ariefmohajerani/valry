package com.valry.app.ui

import android.animation.ValueAnimator
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.valry.app.core.designsystem.component.FluidMorphSheet
import com.valry.app.core.designsystem.motion.BoundsHolder
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import com.valry.app.ui.analytics.AnalyticsScreen
import com.valry.app.ui.analytics.AnalyticsViewModel
import com.valry.app.ui.category.CategoryEditorSheet
import com.valry.app.ui.category.CategoryManageScreen
import com.valry.app.ui.category.CategoryViewModel
import com.valry.app.ui.home.HomeScreen
import com.valry.app.ui.home.HomeViewModel
import com.valry.app.ui.navigation.GlassBottomDock
import com.valry.app.ui.navigation.ValryTab
import com.valry.app.ui.transaction.AddEditTransactionSheet
import com.valry.app.ui.transaction.TransactionSheetViewModel
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlin.math.abs
import kotlinx.coroutines.launch

private data class CategoryEditorRequest(
    val editingCategory: Category?,
    val initialType: TransactionType,
    val linkToTransactionSheet: Boolean,
)

@Composable
fun ValryRootScreen(
    modifier: Modifier = Modifier,
    isDynamicColorEnabled: Boolean = false,
    onToggleDynamicColor: (Boolean) -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val hazeState = rememberHazeState()
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    val homeViewModel: HomeViewModel = hiltViewModel()
    val analyticsViewModel: AnalyticsViewModel = hiltViewModel()
    val categoryViewModel: CategoryViewModel = hiltViewModel()
    val transactionSheetViewModel: TransactionSheetViewModel = hiltViewModel()

    val tabs = ValryTab.entries
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { tabs.size })
    var selectedTab by remember { mutableStateOf(ValryTab.JOURNAL) }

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

    var showTransactionSheet by remember { mutableStateOf(false) }
    var categoryEditorRequest by remember { mutableStateOf<CategoryEditorRequest?>(null) }
    var lastCategoryEditorRequest by remember { mutableStateOf<CategoryEditorRequest?>(null) }
    if (categoryEditorRequest != null) {
        lastCategoryEditorRequest = categoryEditorRequest
    }

    val quickAddOrbBounds = remember { BoundsHolder() }
    var transactionOriginBounds by remember { mutableStateOf<Rect?>(null) }
    var transactionOriginColor by remember { mutableStateOf(Color.Unspecified) }
    var transactionOriginCorner by remember { mutableStateOf(32.dp) }
    var transactionOriginIsOrb by remember { mutableStateOf(true) }

    var categoryOriginBounds by remember { mutableStateOf<Rect?>(null) }
    var categoryOriginColor by remember { mutableStateOf(Color.Unspecified) }
    var categoryOriginCorner by remember { mutableStateOf(22.dp) }

    var transactionSheetProgress by remember { mutableFloatStateOf(0f) }
    var categorySheetProgress by remember { mutableFloatStateOf(0f) }

    val sheetSurfaceColor = MaterialTheme.colorScheme.surfaceContainerLow
    val orbOriginColor = MaterialTheme.colorScheme.primaryContainer
    val primaryCtaColor = MaterialTheme.colorScheme.primary
    val rowOriginColor = MaterialTheme.colorScheme.surfaceContainerLow
    val chipOriginColor = MaterialTheme.colorScheme.secondaryContainer

    BackHandler(enabled = !showTransactionSheet && categoryEditorRequest == null && selectedTab != ValryTab.JOURNAL) {
        selectedTab = ValryTab.JOURNAL
    }

    fun showUndoDeleteSnackbar() {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "Transaksi dihapus",
                actionLabel = "Urungkan",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                homeViewModel.undoDelete()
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

    fun openQuickAddFromOrb() {
        transactionSheetViewModel.startNew()
        transactionOriginBounds = quickAddOrbBounds.rect
        transactionOriginColor = orbOriginColor
        transactionOriginCorner = 32.dp
        transactionOriginIsOrb = true
        showTransactionSheet = true
    }

    fun openQuickAddFromCta(originBounds: Rect?) {
        transactionSheetViewModel.startNew()
        transactionOriginBounds = originBounds ?: quickAddOrbBounds.rect
        transactionOriginColor = if (originBounds != null) primaryCtaColor else orbOriginColor
        transactionOriginCorner = if (originBounds != null) 20.dp else 32.dp
        transactionOriginIsOrb = (originBounds == null)
        showTransactionSheet = true
    }

    fun openEditTransaction(transaction: Transaction, originBounds: Rect?) {
        transactionSheetViewModel.startEdit(transaction)
        transactionOriginBounds = originBounds ?: quickAddOrbBounds.rect
        transactionOriginColor = if (originBounds != null) rowOriginColor else orbOriginColor
        transactionOriginCorner = if (originBounds != null) 22.dp else 32.dp
        transactionOriginIsOrb = false
        showTransactionSheet = true
    }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState)
                .graphicsLayer {
                    if (animationsEnabled) {
                        val topSheetProgress = maxOf(transactionSheetProgress, categorySheetProgress).coerceIn(0f, 1f)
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
                    ValryTab.JOURNAL -> HomeScreen(
                        viewModel = homeViewModel,
                        isDynamicColorEnabled = isDynamicColorEnabled,
                        onToggleDynamicColor = {
                            val next = !isDynamicColorEnabled
                            onToggleDynamicColor(next)
                            showInfoSnackbar(
                                if (next) {
                                    "Warna mengikuti tema Android (Material You)"
                                } else {
                                    "Menggunakan palet M3 Expressive Valry"
                                },
                            )
                        },
                        onAddFirstTransaction = ::openQuickAddFromCta,
                        onEditTransaction = ::openEditTransaction,
                        onTransactionDeleted = ::showUndoDeleteSnackbar,
                        modifier = pageModifier,
                    )

                    ValryTab.INSIGHTS -> AnalyticsScreen(
                        viewModel = analyticsViewModel,
                        onEditTransaction = ::openEditTransaction,
                        modifier = pageModifier,
                    )

                    ValryTab.CATEGORIES -> CategoryManageScreen(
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
                        modifier = pageModifier,
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 92.dp, start = 18.dp, end = 18.dp),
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
            isQuickAddExpanded = showTransactionSheet,
            onSelectTab = { tab -> selectedTab = tab },
            onQuickAddClick = ::openQuickAddFromOrb,
            orbMorphProgress = { if (transactionOriginIsOrb) transactionSheetProgress else 0f },
            onQuickAddBoundsChanged = { bounds -> quickAddOrbBounds.rect = bounds },
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        FluidMorphSheet(
            visible = showTransactionSheet,
            originBoundsInRoot = transactionOriginBounds ?: quickAddOrbBounds.rect,
            originContainerColor = if (transactionOriginColor == Color.Unspecified) {
                orbOriginColor
            } else {
                transactionOriginColor
            },
            sheetContainerColor = sheetSurfaceColor,
            showOriginPlusIcon = transactionOriginIsOrb,
            originCornerRadius = transactionOriginCorner,
            onDismissRequest = { showTransactionSheet = false },
            onProgressChanged = { transactionSheetProgress = it },
        ) {
            AddEditTransactionSheet(
                viewModel = transactionSheetViewModel,
                onDismiss = { showTransactionSheet = false },
                onOpenCreateCategory = { type, originBounds ->
                    categoryOriginBounds = originBounds
                    categoryOriginColor = chipOriginColor
                    categoryOriginCorner = 14.dp
                    categoryEditorRequest = CategoryEditorRequest(
                        editingCategory = null,
                        initialType = type,
                        linkToTransactionSheet = true,
                    )
                },
                onTransactionDeleted = { deleted ->
                    homeViewModel.registerDeletedForUndo(deleted)
                    showUndoDeleteSnackbar()
                },
            )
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
    }
}
