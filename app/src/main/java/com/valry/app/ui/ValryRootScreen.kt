package com.valry.app.ui

import android.animation.ValueAnimator
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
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
import com.valry.app.ui.navigation.CategoriesRoute
import com.valry.app.ui.navigation.GlassBottomDock
import com.valry.app.ui.navigation.InsightsRoute
import com.valry.app.ui.navigation.JournalRoute
import com.valry.app.ui.navigation.ValryTab
import com.valry.app.ui.transaction.AddEditTransactionSheet
import com.valry.app.ui.transaction.TransactionSheetViewModel
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch

private data class CategoryEditorRequest(
    val editingCategory: Category?,
    val initialType: TransactionType,
    val linkToTransactionSheet: Boolean,
)

private fun NavDestination?.tabOrder(): Int = when {
    this?.hasRoute(InsightsRoute::class) == true -> 1
    this?.hasRoute(CategoriesRoute::class) == true -> 2
    else -> 0
}

@Composable
fun ValryRootScreen(
    modifier: Modifier = Modifier,
    isDynamicColorEnabled: Boolean = false,
    onToggleDynamicColor: (Boolean) -> Unit = {},
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val hazeState = rememberHazeState()
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    val homeViewModel: HomeViewModel = hiltViewModel()
    val analyticsViewModel: AnalyticsViewModel = hiltViewModel()
    val categoryViewModel: CategoryViewModel = hiltViewModel()
    val transactionSheetViewModel: TransactionSheetViewModel = hiltViewModel()

    var showTransactionSheet by remember { mutableStateOf(false) }
    var categoryEditorRequest by remember { mutableStateOf<CategoryEditorRequest?>(null) }

    val selectedTab = when {
        backStackEntry?.destination?.hasRoute(InsightsRoute::class) == true -> ValryTab.INSIGHTS
        backStackEntry?.destination?.hasRoute(CategoriesRoute::class) == true -> ValryTab.CATEGORIES
        else -> ValryTab.JOURNAL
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

    fun openQuickAdd() {
        transactionSheetViewModel.startNew()
        showTransactionSheet = true
    }

    fun openEditTransaction(transaction: Transaction) {
        transactionSheetViewModel.startEdit(transaction)
        showTransactionSheet = true
    }

    Box(modifier = modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = JournalRoute,
            enterTransition = {
                if (!animationsEnabled) {
                    EnterTransition.None
                } else {
                    val direction = if (targetState.destination.tabOrder() >= initialState.destination.tabOrder()) {
                        1
                    } else {
                        -1
                    }
                    slideInHorizontally(animationSpec = MotionSpecs.TabSpatialOffsetSpring) { width ->
                        (width * 0.18f * direction).toInt()
                    } + fadeIn(animationSpec = MotionSpecs.TabEffectsSpring) + scaleIn(
                        initialScale = 0.965f,
                        animationSpec = MotionSpecs.TabSpatialFloatSpring,
                    )
                }
            },
            exitTransition = {
                if (!animationsEnabled) {
                    ExitTransition.None
                } else {
                    val direction = if (targetState.destination.tabOrder() >= initialState.destination.tabOrder()) {
                        1
                    } else {
                        -1
                    }
                    slideOutHorizontally(animationSpec = MotionSpecs.TabSpatialOffsetSpring) { width ->
                        (-width * 0.14f * direction).toInt()
                    } + fadeOut(animationSpec = MotionSpecs.TabEffectsSpring) + scaleOut(
                        targetScale = 0.975f,
                        animationSpec = MotionSpecs.TabSpatialFloatSpring,
                    )
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState),
        ) {
            composable<JournalRoute> {
                HomeScreen(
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
                    onAddFirstTransaction = ::openQuickAdd,
                    onEditTransaction = ::openEditTransaction,
                    onTransactionDeleted = ::showUndoDeleteSnackbar,
                )
            }

            composable<InsightsRoute> {
                AnalyticsScreen(
                    viewModel = analyticsViewModel,
                    onEditTransaction = ::openEditTransaction,
                )
            }

            composable<CategoriesRoute> {
                CategoryManageScreen(
                    viewModel = categoryViewModel,
                    onCreateCategoryClick = { type ->
                        categoryEditorRequest = CategoryEditorRequest(
                            editingCategory = null,
                            initialType = type,
                            linkToTransactionSheet = false,
                        )
                    },
                    onEditCategoryClick = { cat ->
                        categoryEditorRequest = CategoryEditorRequest(
                            editingCategory = cat,
                            initialType = cat.type,
                            linkToTransactionSheet = false,
                        )
                    },
                    onShowMessage = ::showInfoSnackbar,
                )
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
            onSelectTab = { tab ->
                if (tab != selectedTab) {
                    navController.navigate(tab.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            },
            onQuickAddClick = ::openQuickAdd,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        if (showTransactionSheet) {
            AddEditTransactionSheet(
                viewModel = transactionSheetViewModel,
                onDismiss = { showTransactionSheet = false },
                onOpenCreateCategory = { type ->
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

        categoryEditorRequest?.let { request ->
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
