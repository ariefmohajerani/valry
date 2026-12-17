package com.valry.app.ui.planning

import android.animation.ValueAnimator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.component.FluidCurrencyDisplay
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.i18n.localizedName
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.core.util.KeypadInputReducer
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.PlannedBill
import com.valry.app.domain.model.SavingGoal
import com.valry.app.ui.transaction.components.TactileAmountKeypad
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun BudgetEditorSheet(
    monthLabel: String,
    expenseCategories: List<Category>,
    initialCategoryId: Long?,
    initialAmount: Long,
    existingBudgetId: Long?,
    onSave: (categoryId: Long?, amount: Long) -> Unit,
    onDelete: (Long) -> Unit,
) {
    val lang = ValryThemeTokens.language
    var selectedCategoryId by remember(initialCategoryId) { mutableStateOf(initialCategoryId) }
    var amount by remember(initialAmount) { mutableLongStateOf(initialAmount) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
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

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = tr("Cakupan Anggaran", "Budget Scope"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) {
                item(key = "overall_budget_chip") {
                    PlanningFilterChip(
                        label = tr("Total Bulanan", "Monthly Total"),
                        selected = selectedCategoryId == null,
                        onClick = { selectedCategoryId = null },
                    )
                }
                items(expenseCategories, key = { it.id }) { cat ->
                    PlanningFilterChip(
                        label = cat.localizedName(lang),
                        selected = selectedCategoryId == cat.id,
                        onClick = { selectedCategoryId = cat.id },
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                FluidCurrencyDisplay(
                    amount = amount,
                    formattedText = CurrencyFormatter.formatRupiah(amount),
                    style = ValryThemeTokens.numeric.displayHero,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlignCenter = true,
                )
            }
        }

        TactileAmountKeypad(
            onDigitTap = { d -> amount = KeypadInputReducer.appendDigit(amount, d) },
            onTripleZeroTap = { amount = KeypadInputReducer.appendTripleZero(amount) },
            onBackspaceTap = { amount = KeypadInputReducer.backspace(amount) },
            onClearAmount = { amount = 0L },
            onQuickIncrementTap = { inc -> amount = KeypadInputReducer.addIncrement(amount, inc) },
        )

        Button(
            onClick = { if (amount > 0L) onSave(selectedCategoryId, amount) },
            enabled = amount > 0L,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Text(tr("Simpan Anggaran", "Save Budget"), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillEditorSheet(
    editingBill: PlannedBill?,
    expenseCategories: List<Category>,
    onSave: (title: String, amount: Long, categoryId: Long, dueEpochDay: Long) -> Unit,
    onDelete: (Long) -> Unit,
) {
    val lang = ValryThemeTokens.language
    var title by remember(editingBill) { mutableStateOf(editingBill?.title.orEmpty()) }
    var amount by remember(editingBill) { mutableLongStateOf(editingBill?.amount ?: 0L) }
    var selectedCategoryId by remember(editingBill, expenseCategories) {
        mutableStateOf(editingBill?.category?.id ?: expenseCategories.firstOrNull()?.id)
    }
    var dueEpochDay by remember(editingBill) {
        mutableLongStateOf(editingBill?.dueEpochDay ?: LocalDate.now().toEpochDay())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTitleError by remember { mutableStateOf(false) }

    val canSave = title.isNotBlank() && amount > 0L && selectedCategoryId != null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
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

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
            items(expenseCategories, key = { it.id }) { cat ->
                PlanningFilterChip(
                    label = cat.localizedName(lang),
                    selected = cat.id == selectedCategoryId,
                    onClick = { selectedCategoryId = cat.id },
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                FluidCurrencyDisplay(
                    amount = amount,
                    formattedText = CurrencyFormatter.formatRupiah(amount),
                    style = ValryThemeTokens.numeric.displayHero,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlignCenter = true,
                )
            }
        }

        TactileAmountKeypad(
            onDigitTap = { d -> amount = KeypadInputReducer.appendDigit(amount, d) },
            onTripleZeroTap = { amount = KeypadInputReducer.appendTripleZero(amount) },
            onBackspaceTap = { amount = KeypadInputReducer.backspace(amount) },
            onClearAmount = { amount = 0L },
            onQuickIncrementTap = { inc -> amount = KeypadInputReducer.addIncrement(amount, inc) },
        )

        Button(
            onClick = {
                val catId = selectedCategoryId
                if (title.isBlank()) {
                    showTitleError = true
                } else if (catId != null && amount > 0L) {
                    onSave(title, amount, catId, dueEpochDay)
                }
            },
            enabled = canSave,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Text(
                text = if (editingBill == null) {
                    tr("Simpan Tagihan", "Save Bill")
                } else {
                    tr("Perbarui Tagihan", "Update Bill")
                },
                style = MaterialTheme.typography.labelLarge,
            )
        }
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
    onSave: (title: String, targetAmount: Long, currentAmount: Long, iconKey: String, colorKey: String) -> Unit,
    onDelete: (Long) -> Unit,
) {
    val isDark = ValryThemeTokens.colors.isDark
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    var title by remember(editingGoal) { mutableStateOf(editingGoal?.title.orEmpty()) }
    var targetAmount by remember(editingGoal) { mutableLongStateOf(editingGoal?.targetAmount ?: 0L) }
    var iconKey by remember(editingGoal) { mutableStateOf(editingGoal?.iconKey ?: "flag") }
    var colorKey by remember(editingGoal) { mutableStateOf(editingGoal?.colorKey ?: "indigo") }
    var showTitleError by remember { mutableStateOf(false) }

    val previewToken = CategoryCatalog.colorFor(colorKey)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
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

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = tr("Target Dana", "Target Amount"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                FluidCurrencyDisplay(
                    amount = targetAmount,
                    formattedText = CurrencyFormatter.formatRupiah(targetAmount),
                    style = ValryThemeTokens.numeric.displayHero,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlignCenter = true,
                )
            }
        }

        TactileAmountKeypad(
            onDigitTap = { d -> targetAmount = KeypadInputReducer.appendDigit(targetAmount, d) },
            onTripleZeroTap = { targetAmount = KeypadInputReducer.appendTripleZero(targetAmount) },
            onBackspaceTap = { targetAmount = KeypadInputReducer.backspace(targetAmount) },
            onClearAmount = { targetAmount = 0L },
            onQuickIncrementTap = { inc -> targetAmount = KeypadInputReducer.addIncrement(targetAmount, inc) },
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                tr("Warna", "Color"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            CategoryCatalog.colors.chunked(4).forEach { rowColors ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowColors.forEach { token ->
                        val isSelected = token.key == colorKey
                        val swatchDesc = tr("Warna ${token.label}", "Color ${token.label}")
                        val animatedRadius by animateDpAsState(
                            targetValue = if (isSelected) 24.dp else 12.dp,
                            animationSpec = MotionSpecs.ShapeMorphSpring,
                            label = "goal_swatch_corner",
                        )
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .tactilePress(withHaptic = true, onClick = { colorKey = token.key })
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
                                            .size(16.dp)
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

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                tr("Ikon", "Icon"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            CategoryCatalog.goalIcons.chunked(4).forEach { rowIcons ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowIcons.forEach { option ->
                        val isSelected = option.key == iconKey
                        val iconDesc = tr("Ikon ${option.label}", "Icon ${option.label}")
                        val tileBg by animateColorAsState(
                            targetValue = if (isSelected) previewToken.container(isDark) else MaterialTheme.colorScheme.surfaceContainer,
                            animationSpec = MotionSpecs.gentleSpring(),
                            label = "goal_icon_bg",
                        )
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .tactilePress(withHaptic = true, onClick = { iconKey = option.key })
                                .semantics {
                                    role = Role.RadioButton
                                    selected = isSelected
                                    contentDescription = iconDesc
                                },
                            shape = RoundedCornerShape(if (isSelected) 22.dp else 12.dp),
                            color = tileBg,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = option.icon,
                                    contentDescription = null,
                                    tint = if (isSelected) previewToken.accent(isDark) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                if (title.isBlank()) {
                    showTitleError = true
                } else if (targetAmount > 0L) {
                    onSave(title, targetAmount, editingGoal?.currentAmount ?: 0L, iconKey, colorKey)
                }
            },
            enabled = title.isNotBlank() && targetAmount > 0L,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Text(
                text = if (editingGoal == null) {
                    tr("Simpan Tujuan", "Save Goal")
                } else {
                    tr("Perbarui Tujuan", "Update Goal")
                },
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
fun GoalDepositSheet(
    goal: SavingGoal,
    onConfirmDeposit: (Long) -> Unit,
) {
    var addedAmount by remember(goal.id) { mutableLongStateOf(0L) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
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

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                FluidCurrencyDisplay(
                    amount = addedAmount,
                    formattedText = CurrencyFormatter.formatRupiah(addedAmount),
                    style = ValryThemeTokens.numeric.displayHero,
                    color = ValryThemeTokens.colors.positive,
                    textAlignCenter = true,
                )
            }
        }

        TactileAmountKeypad(
            onDigitTap = { d -> addedAmount = KeypadInputReducer.appendDigit(addedAmount, d) },
            onTripleZeroTap = { addedAmount = KeypadInputReducer.appendTripleZero(addedAmount) },
            onBackspaceTap = { addedAmount = KeypadInputReducer.backspace(addedAmount) },
            onClearAmount = { addedAmount = 0L },
            onQuickIncrementTap = { inc -> addedAmount = KeypadInputReducer.addIncrement(addedAmount, inc) },
        )

        Button(
            onClick = { if (addedAmount > 0L) onConfirmDeposit(addedAmount) },
            enabled = addedAmount > 0L,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Text(tr("Tambahkan ke Tabungan", "Add to Savings"), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun PlanningFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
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
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = 44.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}
