package com.valry.app.ui.planning

import android.animation.ValueAnimator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Repeat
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.component.CompactFieldSelectorCard
import com.valry.app.core.designsystem.component.NativeAmountInputCard
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.motion.BoundsHolder
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.categoryExpressiveShape
import com.valry.app.core.designsystem.theme.groupedItemShape
import com.valry.app.core.i18n.localizedLabel
import com.valry.app.core.i18n.localizedName
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.domain.model.BillRecurrence
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.PlannedBill
import com.valry.app.domain.model.SavingGoal
import com.valry.app.ui.wallet.LiquidGlassSheetSaveButton
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun BudgetEditorSheet(
    monthLabel: String,
    expenseCategories: List<Category>,
    selectedCategoryId: Long?,
    initialAmount: Long,
    existingBudgetId: Long?,
    glassIntensity: Float = 0.72f,
    onOpenScopePicker: (Rect?) -> Unit = {},
    onSave: (categoryId: Long?, amount: Long) -> Unit,
    onDelete: (Long) -> Unit,
) {
    val isDark = ValryThemeTokens.colors.isDark
    val lang = ValryThemeTokens.language
    var amount by remember(selectedCategoryId, initialAmount) { mutableLongStateOf(initialAmount) }
    val scopeCardBounds = remember { BoundsHolder() }
    val sheetHazeState = rememberHazeState()

    val selectedCategory = remember(expenseCategories, selectedCategoryId) {
        selectedCategoryId?.let { id -> expenseCategories.firstOrNull { it.id == id } }
    }
    val scopeColor = selectedCategory?.let { CategoryCatalog.colorFor(it.colorKey) }
    val scopeIconContainer = scopeColor?.container(isDark) ?: MaterialTheme.colorScheme.primaryContainer
    val scopeIconTint = scopeColor?.accent(isDark) ?: MaterialTheme.colorScheme.onPrimaryContainer
    val scopeIcon = selectedCategory?.let { CategoryCatalog.iconFor(it.iconKey) } ?: Icons.Rounded.AccountBalanceWallet
    val scopeLabel = selectedCategory?.localizedName(lang) ?: tr("Total Bulanan", "Monthly Total")

    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .hazeSource(state = sheetHazeState)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Atur Anggaran", "Set Budget"),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = monthLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (existingBudgetId != null) {
                    IconButton(onClick = { onDelete(existingBudgetId) }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = tr("Hapus anggaran", "Delete budget"),
                            tint = ValryThemeTokens.colors.negative,
                        )
                    }
                }
            }

            CompactFieldSelectorCard(
                caption = tr("Cakupan Anggaran", "Budget Scope"),
                value = scopeLabel,
                icon = scopeIcon,
                iconContainerColor = scopeIconContainer,
                iconTint = scopeIconTint,
                badgeShape = if (selectedCategory != null) {
                    categoryExpressiveShape(selectedCategory.iconKey)
                } else {
                    RoundedCornerShape(12.dp)
                },
                onClick = { onOpenScopePicker(scopeCardBounds.rect) },
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { scopeCardBounds.rect = it.boundsInRoot() },
            )

            NativeAmountInputCard(
                amount = amount,
                onAmountChange = { amount = it },
                label = tr("Batas Anggaran", "Budget Limit"),
                amountColor = if (amount > 0L) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                autoFocusOnAppear = true,
                imeAction = ImeAction.Done,
                showQuickIncrements = true,
            )
        }

        LiquidGlassSheetSaveButton(
            text = tr("Simpan Anggaran", "Save Budget"),
            enabled = amount > 0L,
            hazeState = sheetHazeState,
            glassIntensity = glassIntensity,
            onClick = { if (amount > 0L) onSave(selectedCategoryId, amount) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.dp, vertical = 14.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillEditorSheet(
    editingBill: PlannedBill?,
    expenseCategories: List<Category>,
    selectedCategoryId: Long?,
    glassIntensity: Float = 0.72f,
    onOpenCategoryPicker: (Rect?) -> Unit = {},
    onSave: (
        title: String,
        amount: Long,
        categoryId: Long,
        dueEpochDay: Long,
        recurrence: BillRecurrence,
        reminderDaysBefore: Int,
    ) -> Unit,
    onDelete: (Long) -> Unit,
) {
    val isDark = ValryThemeTokens.colors.isDark
    val lang = ValryThemeTokens.language
    var title by remember(editingBill) { mutableStateOf(editingBill?.title.orEmpty()) }
    var amount by remember(editingBill) { mutableLongStateOf(editingBill?.amount ?: 0L) }
    var dueEpochDay by remember(editingBill) {
        mutableLongStateOf(editingBill?.dueEpochDay ?: LocalDate.now().toEpochDay())
    }
    var recurrence by remember(editingBill) {
        mutableStateOf(editingBill?.recurrence ?: BillRecurrence.ONCE)
    }
    var reminderDaysBefore by remember(editingBill) {
        mutableIntStateOf(editingBill?.reminderDaysBefore ?: -1)
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTitleError by remember { mutableStateOf(false) }
    val categoryCardBounds = remember { BoundsHolder() }
    val sheetHazeState = rememberHazeState()

    val resolvedCategory = remember(expenseCategories, selectedCategoryId, editingBill) {
        expenseCategories.firstOrNull { it.id == selectedCategoryId }
            ?: editingBill?.category
            ?: expenseCategories.firstOrNull()
    }
    val canSave = title.isNotBlank() && amount > 0L && resolvedCategory != null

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (editingBill == null) tr("Tagihan Baru", "New Bill") else tr("Ubah Tagihan", "Edit Bill"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .tactilePress(withHaptic = true, onClick = { showDatePicker = true })
                            .semantics { role = Role.Button },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = tr("Pilih jatuh tempo", "Select due date"),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = DateRangeHelper.formatDateChipLabel(dueEpochDay, language = lang),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    if (editingBill != null) {
                        IconButton(onClick = { onDelete(editingBill.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = tr("Hapus tagihan", "Delete bill"),
                                tint = ValryThemeTokens.colors.negative,
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    if (it.length <= 40) {
                        title = it
                        if (showTitleError && it.isNotBlank()) showTitleError = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(tr("Nama tagihan", "Bill name")) },
                placeholder = { Text(tr("Misal: Listrik PLN, WiFi, Kontrakan", "e.g., Electricity, WiFi, Rent")) },
                isError = showTitleError,
                supportingText = if (showTitleError) {
                    { Text(tr("Nama tagihan tidak boleh kosong", "Bill name cannot be empty")) }
                } else {
                    null
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )

            if (resolvedCategory != null) {
                val catToken = CategoryCatalog.colorFor(resolvedCategory.colorKey)
                CompactFieldSelectorCard(
                    caption = tr("Kategori Tagihan", "Bill Category"),
                    value = resolvedCategory.localizedName(lang),
                    icon = CategoryCatalog.iconFor(resolvedCategory.iconKey),
                    iconContainerColor = catToken.container(isDark),
                    iconTint = catToken.accent(isDark),
                    badgeShape = categoryExpressiveShape(resolvedCategory.iconKey),
                    onClick = { onOpenCategoryPicker(categoryCardBounds.rect) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { categoryCardBounds.rect = it.boundsInRoot() },
                )
            }

            NativeAmountInputCard(
                amount = amount,
                onAmountChange = { amount = it },
                label = tr("Nominal Tagihan", "Bill Amount"),
                amountColor = if (amount > 0L) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                autoFocusOnAppear = false,
                imeAction = ImeAction.Done,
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Repeat,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = tr("Siklus Tagihan", "Repeat"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    val cycles = listOf(
                        BillRecurrence.ONCE to tr("Sekali", "Once"),
                        BillRecurrence.WEEKLY to tr("Mingguan", "Weekly"),
                        BillRecurrence.MONTHLY to tr("Bulanan", "Monthly"),
                        BillRecurrence.YEARLY to tr("Tahunan", "Yearly"),
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(cycles, key = { it.first.wireKey }) { (cycle, label) ->
                            val isSelected = recurrence == cycle
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .tactilePress(withHaptic = true) { recurrence = cycle }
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
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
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

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = tr("Pengingat Jatuh Tempo", "Due Reminder"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    val reminders = listOf(
                        -1 to tr("Mati", "Off"),
                        0 to tr("Hari-H", "Due day"),
                        1 to tr("H-1", "1d before"),
                        3 to tr("H-3", "3d before"),
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(reminders, key = { it.first }) { (days, label) ->
                            val isSelected = reminderDaysBefore == days
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .tactilePress(withHaptic = true) { reminderDaysBefore = days }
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
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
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

                    if (reminderDaysBefore >= 0) {
                        Text(
                            text = tr(
                                "Notifikasi jam 09:00 sesuai zona waktu perangkat",
                                "Notifies at 09:00 device local time",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        LiquidGlassSheetSaveButton(
            text = if (editingBill == null) {
                tr("Simpan Tagihan", "Save Bill")
            } else {
                tr("Perbarui Tagihan", "Update Bill")
            },
            enabled = canSave,
            hazeState = sheetHazeState,
            glassIntensity = glassIntensity,
            onClick = {
                val catId = resolvedCategory?.id
                if (title.isBlank()) {
                    showTitleError = true
                } else if (catId != null && amount > 0L) {
                    onSave(title, amount, catId, dueEpochDay, recurrence, reminderDaysBefore)
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.dp, vertical = 14.dp),
        )
    }

    if (showDatePicker) {
        val initialMillis = LocalDate.ofEpochDay(dueEpochDay)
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
                            dueEpochDay = Instant.ofEpochMilli(millis)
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
fun GoalEditorSheet(
    editingGoal: SavingGoal?,
    selectedColorKey: String,
    selectedIconKey: String,
    glassIntensity: Float = 0.72f,
    onOpenColorPicker: (Rect?) -> Unit = {},
    onOpenIconPicker: (Rect?) -> Unit = {},
    onSave: (title: String, targetAmount: Long, currentAmount: Long, iconKey: String, colorKey: String) -> Unit,
    onDelete: (Long) -> Unit,
) {
    val isDark = ValryThemeTokens.colors.isDark
    val lang = ValryThemeTokens.language
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    var title by remember(editingGoal) { mutableStateOf(editingGoal?.title.orEmpty()) }
    var targetAmount by remember(editingGoal) { mutableLongStateOf(editingGoal?.targetAmount ?: 0L) }
    var showTitleError by remember { mutableStateOf(false) }
    val colorCardBounds = remember { BoundsHolder() }
    val iconCardBounds = remember { BoundsHolder() }
    val sheetHazeState = rememberHazeState()

    val previewToken = CategoryCatalog.colorFor(selectedColorKey)
    val previewContainerTarget = previewToken.container(isDark)
    val previewAccentTarget = previewToken.accent(isDark)
    val previewContainer by animateColorAsState(
        targetValue = previewContainerTarget,
        animationSpec = MotionSpecs.gentleSpring(),
        label = "goal_preview_container",
    )
    val previewAccent by animateColorAsState(
        targetValue = previewAccentTarget,
        animationSpec = MotionSpecs.gentleSpring(),
        label = "goal_preview_accent",
    )
    val previewIconOption = CategoryCatalog.goalIcons.firstOrNull { it.key == selectedIconKey }
        ?: CategoryCatalog.goalIcons.first()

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (editingGoal == null) tr("Tujuan Baru", "New Goal") else tr("Ubah Tujuan", "Edit Goal"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                if (editingGoal != null) {
                    IconButton(onClick = { onDelete(editingGoal.id) }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = tr("Hapus tujuan", "Delete goal"),
                            tint = ValryThemeTokens.colors.negative,
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    if (it.length <= 40) {
                        title = it
                        if (showTitleError && it.isNotBlank()) showTitleError = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(tr("Nama tujuan", "Goal name")) },
                placeholder = { Text(tr("Misal: Dana Darurat, Laptop, Liburan", "e.g., Emergency Fund, Laptop, Vacation")) },
                isError = showTitleError,
                supportingText = if (showTitleError) {
                    { Text(tr("Nama tujuan tidak boleh kosong", "Goal name cannot be empty")) }
                } else {
                    null
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )

            NativeAmountInputCard(
                amount = targetAmount,
                onAmountChange = { targetAmount = it },
                label = tr("Target Dana", "Target Amount"),
                amountColor = if (targetAmount > 0L) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                autoFocusOnAppear = false,
                imeAction = ImeAction.Done,
                showQuickIncrements = true,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val resolvedContainer = if (animationsEnabled) previewContainer else previewContainerTarget
                val resolvedAccent = if (animationsEnabled) previewAccent else previewAccentTarget

                CompactFieldSelectorCard(
                    caption = tr("Warna", "Color"),
                    value = previewToken.label,
                    iconContainerColor = resolvedContainer,
                    leadingDotColor = resolvedAccent,
                    badgeShape = CircleShape,
                    onClick = { onOpenColorPicker(colorCardBounds.rect) },
                    modifier = Modifier
                        .weight(1f)
                        .onGloballyPositioned { colorCardBounds.rect = it.boundsInRoot() },
                )

                CompactFieldSelectorCard(
                    caption = tr("Ikon", "Icon"),
                    value = previewIconOption.localizedLabel(lang),
                    icon = previewIconOption.icon,
                    iconContainerColor = resolvedContainer,
                    iconTint = resolvedAccent,
                    badgeShape = RoundedCornerShape(11.dp),
                    onClick = { onOpenIconPicker(iconCardBounds.rect) },
                    modifier = Modifier
                        .weight(1f)
                        .onGloballyPositioned { iconCardBounds.rect = it.boundsInRoot() },
                )
            }
        }

        LiquidGlassSheetSaveButton(
            text = if (editingGoal == null) {
                tr("Simpan Tujuan", "Save Goal")
            } else {
                tr("Perbarui Tujuan", "Update Goal")
            },
            enabled = title.isNotBlank() && targetAmount > 0L,
            hazeState = sheetHazeState,
            glassIntensity = glassIntensity,
            onClick = {
                if (title.isBlank()) {
                    showTitleError = true
                } else if (targetAmount > 0L) {
                    onSave(title, targetAmount, editingGoal?.currentAmount ?: 0L, selectedIconKey, selectedColorKey)
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.dp, vertical = 14.dp),
        )
    }
}

@Composable
fun GoalDepositSheet(
    goal: SavingGoal,
    glassIntensity: Float = 0.72f,
    onConfirmDeposit: (Long) -> Unit,
) {
    var addedAmount by remember(goal.id) { mutableLongStateOf(0L) }
    val sheetHazeState = rememberHazeState()

    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .hazeSource(state = sheetHazeState)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column {
                Text(
                    text = tr("Tambah Dana Tujuan", "Add Goal Funds"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = tr(
                        "${goal.title} · Sisa target ${CurrencyFormatter.formatRupiah(goal.remainingAmount)}",
                        "${goal.title} · ${CurrencyFormatter.formatRupiah(goal.remainingAmount)} remaining",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            NativeAmountInputCard(
                amount = addedAmount,
                onAmountChange = { addedAmount = it },
                label = tr("Nominal Setoran", "Deposit Amount"),
                amountColor = if (addedAmount > 0L) ValryThemeTokens.colors.positive else MaterialTheme.colorScheme.onSurfaceVariant,
                autoFocusOnAppear = true,
                imeAction = ImeAction.Done,
                showQuickIncrements = true,
            )
        }

        LiquidGlassSheetSaveButton(
            text = tr("Tambahkan ke Tabungan", "Add to Savings"),
            enabled = addedAmount > 0L,
            hazeState = sheetHazeState,
            glassIntensity = glassIntensity,
            onClick = { if (addedAmount > 0L) onConfirmDeposit(addedAmount) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.dp, vertical = 14.dp),
        )
    }
}

@Composable
fun BudgetScopePickerSheet(
    expenseCategories: List<Category>,
    selectedCategoryId: Long?,
    onSelectCategoryId: (Long?) -> Unit,
) {
    val isDark = ValryThemeTokens.colors.isDark
    val lang = ValryThemeTokens.language

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = tr("Pilih Cakupan Anggaran", "Choose Budget Scope"),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 10.dp),
        )

        val totalCount = 1 + expenseCategories.size
        PlanningScopeOptionRow(
            label = tr("Total Bulanan", "Monthly Total"),
            subtitle = tr("Semua pengeluaran dalam bulan ini", "All monthly expenses combined"),
            icon = Icons.Rounded.AccountBalanceWallet,
            iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
            iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
            badgeShape = RoundedCornerShape(12.dp),
            selected = selectedCategoryId == null,
            shape = groupedItemShape(0, totalCount),
            onClick = { onSelectCategoryId(null) },
        )

        expenseCategories.forEachIndexed { idx, category ->
            val colorToken = CategoryCatalog.colorFor(category.colorKey)
            PlanningScopeOptionRow(
                label = category.localizedName(lang),
                subtitle = null,
                icon = CategoryCatalog.iconFor(category.iconKey),
                iconContainerColor = colorToken.container(isDark),
                iconTint = colorToken.accent(isDark),
                badgeShape = categoryExpressiveShape(category.iconKey),
                selected = category.id == selectedCategoryId,
                shape = groupedItemShape(idx + 1, totalCount),
                onClick = { onSelectCategoryId(category.id) },
            )
        }
    }
}

@Composable
fun PlanningCategoryPickerSheet(
    expenseCategories: List<Category>,
    selectedCategoryId: Long?,
    onSelectCategoryId: (Long) -> Unit,
) {
    val isDark = ValryThemeTokens.colors.isDark
    val lang = ValryThemeTokens.language

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = tr("Pilih Kategori Tagihan", "Choose Bill Category"),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 10.dp),
        )

        expenseCategories.forEachIndexed { idx, category ->
            val colorToken = CategoryCatalog.colorFor(category.colorKey)
            PlanningScopeOptionRow(
                label = category.localizedName(lang),
                subtitle = null,
                icon = CategoryCatalog.iconFor(category.iconKey),
                iconContainerColor = colorToken.container(isDark),
                iconTint = colorToken.accent(isDark),
                badgeShape = categoryExpressiveShape(category.iconKey),
                selected = category.id == selectedCategoryId,
                shape = groupedItemShape(idx, expenseCategories.size),
                onClick = { onSelectCategoryId(category.id) },
            )
        }
    }
}

@Composable
fun GoalColorPickerSheet(
    selectedColorKey: String,
    onSelectColorKey: (String) -> Unit,
) {
    val isDark = ValryThemeTokens.colors.isDark
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = tr("Pilih Warna Tujuan", "Choose Goal Color"),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )

        CategoryCatalog.colors.chunked(4).forEach { rowColors ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowColors.forEach { token ->
                    val isSelected = token.key == selectedColorKey
                    val swatchDesc = tr("Warna ${token.label}", "Color ${token.label}")
                    val animatedRadius by animateDpAsState(
                        targetValue = if (isSelected) 24.dp else 12.dp,
                        animationSpec = MotionSpecs.ShapeMorphSpring,
                        label = "goal_picker_swatch_corner",
                    )
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .tactilePress(withHaptic = true, onClick = { onSelectColorKey(token.key) })
                            .semantics {
                                role = Role.RadioButton
                                selected = isSelected
                                contentDescription = swatchDesc
                            },
                        shape = RoundedCornerShape(if (animationsEnabled) animatedRadius else 14.dp),
                        color = token.container(isDark),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isSelected) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = token.accent(isDark))
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(token.accent(isDark)),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GoalIconPickerSheet(
    selectedColorKey: String,
    selectedIconKey: String,
    onSelectIconKey: (String) -> Unit,
) {
    val isDark = ValryThemeTokens.colors.isDark
    val lang = ValryThemeTokens.language
    val previewToken = CategoryCatalog.colorFor(selectedColorKey)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = tr("Pilih Ikon Tujuan", "Choose Goal Icon"),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )

        CategoryCatalog.goalIcons.chunked(4).forEach { rowIcons ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowIcons.forEach { option ->
                    val isSelected = option.key == selectedIconKey
                    val iconDesc = tr("Ikon ${option.localizedLabel(lang)}", "Icon ${option.localizedLabel(lang)}")
                    val tileBg by animateColorAsState(
                        targetValue = if (isSelected) previewToken.container(isDark) else MaterialTheme.colorScheme.surfaceContainer,
                        animationSpec = MotionSpecs.gentleSpring(),
                        label = "goal_picker_icon_bg",
                    )
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .tactilePress(withHaptic = true, onClick = { onSelectIconKey(option.key) })
                            .semantics {
                                role = Role.RadioButton
                                selected = isSelected
                                contentDescription = iconDesc
                            },
                        shape = RoundedCornerShape(if (isSelected) 22.dp else 14.dp),
                        color = tileBg,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = null,
                                tint = if (isSelected) previewToken.accent(isDark) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanningScopeOptionRow(
    label: String,
    subtitle: String?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconContainerColor: androidx.compose.ui.graphics.Color,
    iconTint: androidx.compose.ui.graphics.Color,
    badgeShape: androidx.compose.ui.graphics.Shape,
    selected: Boolean,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .tactilePress(withHaptic = true, onClick = onClick)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            },
        shape = shape,
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(badgeShape)
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
