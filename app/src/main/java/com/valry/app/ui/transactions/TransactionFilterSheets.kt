package com.valry.app.ui.transactions

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.component.ExpressiveSegmentedControl
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.categoryExpressiveShape
import com.valry.app.core.designsystem.theme.groupedItemShape
import com.valry.app.core.designsystem.theme.walletExpressiveShape
import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.i18n.localizedLabel
import com.valry.app.core.i18n.localizedName
import com.valry.app.core.i18n.pick
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.model.Wallet
import com.valry.app.domain.transaction.TransactionPeriodFilter
import com.valry.app.domain.transaction.TransactionSortOrder
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

@Composable
private fun FilterSheetHeader(
    title: String,
    canReset: Boolean,
    onReset: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        TextButton(
            onClick = onReset,
            enabled = canReset,
            modifier = Modifier.heightIn(min = 44.dp),
        ) {
            Text(
                text = "Reset",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            )
        }
    }
}

@Composable
private fun ApplyFilterButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    val resolvedLabel = label ?: tr("Terapkan", "Apply")
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        Text(text = resolvedLabel, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun TransactionTypeSortSheet(
    initialType: TransactionType?,
    initialSortOrder: TransactionSortOrder,
    sessionKey: Int,
    onApply: (TransactionType?, TransactionSortOrder) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val lang = ValryThemeTokens.language
    var draftType by remember(sessionKey) { mutableStateOf(initialType) }
    var draftSort by remember(sessionKey) { mutableStateOf(initialSortOrder) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        FilterSheetHeader(
            title = tr("Tipe & Urutan", "Type & Sort"),
            canReset = draftType != null || draftSort != TransactionSortOrder.NEWEST,
            onReset = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                draftType = null
                draftSort = TransactionSortOrder.NEWEST
            },
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = tr("Tipe Transaksi", "Transaction Type"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ExpressiveSegmentedControl(
                items = listOf<TransactionType?>(null, TransactionType.EXPENSE, TransactionType.INCOME),
                selectedItem = draftType,
                onItemSelected = { draftType = it },
                label = { type ->
                    type?.localizedLabel(lang) ?: lang.pick("Semua", "All")
                },
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                horizontalPaddingDp = 8,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = tr("Urutkan Berdasarkan", "Sort By"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            val entries = TransactionSortOrder.entries
            entries.forEachIndexed { index, order ->
                val selected = order == draftSort
                Surface(
                    shape = groupedItemShape(
                        index = index,
                        count = entries.size,
                        outerRadius = 22.dp,
                        innerRadius = 8.dp,
                    ),
                    color = if (selected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = selected,
                            role = Role.RadioButton,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                draftSort = order
                            },
                        ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = order.localizedLabel(lang),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (selected) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                        RadioButton(
                            selected = selected,
                            onClick = null,
                        )
                    }
                }
            }
        }

        ApplyFilterButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onApply(draftType, draftSort)
            },
        )
    }
}

@Composable
fun TransactionCategoryFilterSheet(
    categories: List<Category>,
    initialCategoryIds: Set<Long>,
    sessionKey: Int,
    onApply: (Set<Long>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val isDark = ValryThemeTokens.colors.isDark
    val lang = ValryThemeTokens.language
    var draftIds by remember(sessionKey) { mutableStateOf(initialCategoryIds) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FilterSheetHeader(
            title = tr("Pilih Kategori", "Select Categories"),
            canReset = draftIds.isNotEmpty(),
            onReset = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                draftIds = emptySet()
            },
        )

        Text(
            text = if (draftIds.isEmpty()) {
                tr(
                    "Menampilkan semua kategori. Ketuk untuk memilih satu atau lebih.",
                    "Showing all categories. Tap to select one or more.",
                )
            } else {
                tr("${draftIds.size} kategori dipilih", "${draftIds.size} categories selected")
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (categories.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = tr("Belum ada kategori aktif yang tersedia.", "No active categories available yet."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            val rows = remember(categories) { categories.chunked(4) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEach { category ->
                            val isSelected = category.id in draftIds
                            val token = CategoryCatalog.colorFor(category.colorKey)
                            val icon = CategoryCatalog.iconFor(category.iconKey)
                            val iconBg = if (isSelected) {
                                token.container(isDark)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                            val iconTint = token.accent(isDark)
                            val displayName = category.localizedName(lang)

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .tactilePress(
                                        withHaptic = true,
                                        onClick = {
                                            draftIds = if (isSelected) {
                                                draftIds - category.id
                                            } else {
                                                draftIds + category.id
                                            }
                                        },
                                    )
                                    .padding(vertical = 4.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(
                                                if (isSelected) {
                                                    categoryExpressiveShape(category.iconKey)
                                                } else {
                                                    CircleShape
                                                },
                                            )
                                            .background(iconBg)
                                            .then(
                                                if (isSelected) {
                                                    Modifier.border(
                                                        width = 2.dp,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        shape = categoryExpressiveShape(category.iconKey),
                                                    )
                                                } else {
                                                    Modifier
                                                },
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = displayName,
                                            tint = iconTint,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }

                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(12.dp),
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        repeat(4 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        ApplyFilterButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onApply(draftIds)
            },
        )
    }
}

private enum class PeriodMode(val titleId: String, val titleEn: String) {
    ALL("Semua", "All"),
    CURRENT_MONTH("Bulan Ini", "This Month"),
    MONTH_YEAR("Bulan-Tahun", "Month & Year"),
    YEAR("Tahun", "Year"),
    SINGLE_DATE("Tanggal", "Single Date"),
    DATE_RANGE("Rentang", "Date Range"),
}

private enum class ActiveDateDialogTarget {
    SINGLE,
    RANGE_START,
    RANGE_END,
}

private val indonesianShortMonths = listOf(
    "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
    "Jul", "Agu", "Sep", "Okt", "Nov", "Des",
)

private val englishShortMonths = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionPeriodFilterSheet(
    initialPeriod: TransactionPeriodFilter,
    sessionKey: Int,
    onApply: (TransactionPeriodFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val lang = ValryThemeTokens.language
    val today = remember { LocalDate.now() }
    val currentMonth = remember(today) { YearMonth.from(today) }

    var selectedMode by remember(sessionKey) {
        mutableStateOf(
            when (initialPeriod) {
                TransactionPeriodFilter.All -> PeriodMode.ALL
                TransactionPeriodFilter.CurrentMonth -> PeriodMode.CURRENT_MONTH
                is TransactionPeriodFilter.MonthYear -> PeriodMode.MONTH_YEAR
                is TransactionPeriodFilter.Year -> PeriodMode.YEAR
                is TransactionPeriodFilter.SingleDate -> PeriodMode.SINGLE_DATE
                is TransactionPeriodFilter.DateRange -> PeriodMode.DATE_RANGE
            },
        )
    }
    var draftMonthYear by remember(sessionKey) {
        mutableStateOf(
            (initialPeriod as? TransactionPeriodFilter.MonthYear)?.yearMonth ?: currentMonth,
        )
    }
    var draftYear by remember(sessionKey) {
        mutableIntStateOf(
            (initialPeriod as? TransactionPeriodFilter.Year)?.year ?: currentMonth.year,
        )
    }
    var draftSingleDay by remember(sessionKey) {
        mutableLongStateOf(
            (initialPeriod as? TransactionPeriodFilter.SingleDate)?.epochDay ?: today.toEpochDay(),
        )
    }
    var draftRangeStart by remember(sessionKey) {
        mutableLongStateOf(
            (initialPeriod as? TransactionPeriodFilter.DateRange)?.let {
                minOf(it.startEpochDay, it.endEpochDay)
            } ?: today.minusDays(6L).toEpochDay(),
        )
    }
    var draftRangeEnd by remember(sessionKey) {
        mutableLongStateOf(
            (initialPeriod as? TransactionPeriodFilter.DateRange)?.let {
                maxOf(it.startEpochDay, it.endEpochDay)
            } ?: today.toEpochDay(),
        )
    }
    var dateDialogTarget by remember { mutableStateOf<ActiveDateDialogTarget?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FilterSheetHeader(
            title = tr("Pilih Periode Transaksi", "Select Period"),
            canReset = selectedMode != PeriodMode.ALL,
            onReset = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                selectedMode = PeriodMode.ALL
            },
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val modes = PeriodMode.entries
            modes.forEachIndexed { index, mode ->
                val isSelected = selectedMode == mode
                val inlineSummary = when (mode) {
                    PeriodMode.ALL -> null
                    PeriodMode.CURRENT_MONTH -> DateRangeHelper.formatShortMonthYear(currentMonth, lang)
                    PeriodMode.MONTH_YEAR -> DateRangeHelper.formatShortMonthYear(draftMonthYear, lang)
                    PeriodMode.YEAR -> draftYear.toString()
                    PeriodMode.SINGLE_DATE -> DateRangeHelper.formatShortDate(draftSingleDay, lang)
                    PeriodMode.DATE_RANGE -> {
                        "${DateRangeHelper.formatShortDate(draftRangeStart, lang)} - ${DateRangeHelper.formatShortDate(draftRangeEnd, lang)}"
                    }
                }

                Surface(
                    shape = groupedItemShape(
                        index = index,
                        count = modes.size,
                        outerRadius = 22.dp,
                        innerRadius = 8.dp,
                    ),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = isSelected,
                                    role = Role.RadioButton,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedMode = mode
                                    },
                                )
                                .heightIn(min = 52.dp)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lang.pick(mode.titleId, mode.titleEn),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                                if (inlineSummary != null) {
                                    Text(
                                        text = inlineSummary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            }
                            RadioButton(
                                selected = isSelected,
                                onClick = null,
                            )
                        }

                        AnimatedVisibility(
                            visible = isSelected && mode == PeriodMode.MONTH_YEAR,
                            enter = fadeIn(MotionSpecs.gentleSpring()) + expandVertically(MotionSpecs.gentleSpring()),
                            exit = fadeOut(MotionSpecs.gentleSpring()) + shrinkVertically(MotionSpecs.gentleSpring()),
                        ) {
                            MonthYearInlinePicker(
                                selectedMonthYear = draftMonthYear,
                                onSelectMonthYear = { draftMonthYear = it },
                            )
                        }

                        AnimatedVisibility(
                            visible = isSelected && mode == PeriodMode.YEAR,
                            enter = fadeIn(MotionSpecs.gentleSpring()) + expandVertically(MotionSpecs.gentleSpring()),
                            exit = fadeOut(MotionSpecs.gentleSpring()) + shrinkVertically(MotionSpecs.gentleSpring()),
                        ) {
                            YearInlinePicker(
                                selectedYear = draftYear,
                                maxYear = currentMonth.year,
                                onSelectYear = { draftYear = it },
                            )
                        }

                        AnimatedVisibility(
                            visible = isSelected && mode == PeriodMode.SINGLE_DATE,
                            enter = fadeIn(MotionSpecs.gentleSpring()) + expandVertically(MotionSpecs.gentleSpring()),
                            exit = fadeOut(MotionSpecs.gentleSpring()) + shrinkVertically(MotionSpecs.gentleSpring()),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                            ) {
                                DateSelectorButton(
                                    label = DateRangeHelper.formatFullDate(draftSingleDay, lang),
                                    onClick = { dateDialogTarget = ActiveDateDialogTarget.SINGLE },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = isSelected && mode == PeriodMode.DATE_RANGE,
                            enter = fadeIn(MotionSpecs.gentleSpring()) + expandVertically(MotionSpecs.gentleSpring()),
                            exit = fadeOut(MotionSpecs.gentleSpring()) + shrinkVertically(MotionSpecs.gentleSpring()),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                DateSelectorButton(
                                    label = tr(
                                        "Dari: ${DateRangeHelper.formatShortDate(draftRangeStart, lang)}",
                                        "From: ${DateRangeHelper.formatShortDate(draftRangeStart, lang)}",
                                    ),
                                    onClick = { dateDialogTarget = ActiveDateDialogTarget.RANGE_START },
                                    modifier = Modifier.weight(1f),
                                )
                                DateSelectorButton(
                                    label = tr(
                                        "Sampai: ${DateRangeHelper.formatShortDate(draftRangeEnd, lang)}",
                                        "To: ${DateRangeHelper.formatShortDate(draftRangeEnd, lang)}",
                                    ),
                                    onClick = { dateDialogTarget = ActiveDateDialogTarget.RANGE_END },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }

        ApplyFilterButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val result = when (selectedMode) {
                    PeriodMode.ALL -> TransactionPeriodFilter.All
                    PeriodMode.CURRENT_MONTH -> TransactionPeriodFilter.CurrentMonth
                    PeriodMode.MONTH_YEAR -> TransactionPeriodFilter.MonthYear(draftMonthYear)
                    PeriodMode.YEAR -> TransactionPeriodFilter.Year(draftYear)
                    PeriodMode.SINGLE_DATE -> TransactionPeriodFilter.SingleDate(draftSingleDay)
                    PeriodMode.DATE_RANGE -> TransactionPeriodFilter.DateRange(
                        startEpochDay = minOf(draftRangeStart, draftRangeEnd),
                        endEpochDay = maxOf(draftRangeStart, draftRangeEnd),
                    )
                }
                onApply(result)
            },
        )
    }

    dateDialogTarget?.let { target ->
        val initialEpochDay = when (target) {
            ActiveDateDialogTarget.SINGLE -> draftSingleDay
            ActiveDateDialogTarget.RANGE_START -> draftRangeStart
            ActiveDateDialogTarget.RANGE_END -> draftRangeEnd
        }
        val initialMillis = LocalDate.ofEpochDay(initialEpochDay)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

        DatePickerDialog(
            onDismissRequest = { dateDialogTarget = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val pickedEpochDay = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toEpochDay()
                            when (target) {
                                ActiveDateDialogTarget.SINGLE -> draftSingleDay = pickedEpochDay
                                ActiveDateDialogTarget.RANGE_START -> {
                                    draftRangeStart = pickedEpochDay
                                    if (draftRangeStart > draftRangeEnd) {
                                        draftRangeEnd = pickedEpochDay
                                    }
                                }
                                ActiveDateDialogTarget.RANGE_END -> {
                                    draftRangeEnd = pickedEpochDay
                                    if (draftRangeEnd < draftRangeStart) {
                                        draftRangeStart = pickedEpochDay
                                    }
                                }
                            }
                        }
                        dateDialogTarget = null
                    },
                ) {
                    Text(tr("Pilih", "Select"))
                }
            },
            dismissButton = {
                TextButton(onClick = { dateDialogTarget = null }) {
                    Text(tr("Batal", "Cancel"))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun MonthYearInlinePicker(
    selectedMonthYear: YearMonth,
    onSelectMonthYear: (YearMonth) -> Unit,
) {
    val months = if (ValryThemeTokens.language == ValryLanguage.ENGLISH) {
        englishShortMonths
    } else {
        indonesianShortMonths
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { onSelectMonthYear(selectedMonthYear.minusYears(1)) },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = tr("Tahun sebelumnya", "Previous year"),
                    )
                }
                Text(
                    text = selectedMonthYear.year.toString(),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                IconButton(
                    onClick = { onSelectMonthYear(selectedMonthYear.plusYears(1)) },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = tr("Tahun berikutnya", "Next year"),
                    )
                }
            }
        }

        val monthChunks = remember { (1..12).chunked(4) }
        monthChunks.forEach { rowMonths ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                rowMonths.forEach { monthNum ->
                    val isSelected = selectedMonthYear.monthValue == monthNum
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectMonthYear(YearMonth.of(selectedMonthYear.year, monthNum))
                            },
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = months[monthNum - 1],
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YearInlinePicker(
    selectedYear: Int,
    maxYear: Int,
    onSelectYear: (Int) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { onSelectYear(selectedYear - 1) }) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = tr("Tahun sebelumnya", "Previous year"),
                    )
                }
                Text(
                    text = selectedYear.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                IconButton(onClick = { onSelectYear(selectedYear + 1) }) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = tr("Tahun berikutnya", "Next year"),
                    )
                }
            }
        }

        val quickYears = remember(maxYear) { listOf(maxYear - 2, maxYear - 1, maxYear) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            quickYears.forEach { year ->
                val isSelected = selectedYear == year
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectYear(year) },
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = year.toString(),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DateSelectorButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarToday,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun TransactionWalletFilterSheet(
    wallets: List<Wallet>,
    initialWalletIds: Set<Long>,
    sessionKey: Int,
    onApply: (Set<Long>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val lang = ValryThemeTokens.language
    val isDark = ValryThemeTokens.colors.isDark
    var draftIds by remember(sessionKey) { mutableStateOf(initialWalletIds) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FilterSheetHeader(
            title = tr("Pilih Dompet", "Select Wallets"),
            canReset = draftIds.isNotEmpty(),
            onReset = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                draftIds = emptySet()
            },
        )

        Text(
            text = if (draftIds.isEmpty()) {
                tr(
                    "Menampilkan semua dompet. Ketuk untuk memfilter satu atau lebih.",
                    "Showing all wallets. Tap to filter one or more.",
                )
            } else {
                tr("${draftIds.size} dompet dipilih", "${draftIds.size} wallets selected")
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (wallets.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = tr("Belum ada dompet aktif.", "No active wallets yet."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 340.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                wallets.forEachIndexed { index, wallet ->
                    val isSelected = wallet.id in draftIds
                    val token = CategoryCatalog.colorFor(wallet.colorKey)
                    val icon = CategoryCatalog.iconFor(wallet.iconKey)

                    Surface(
                        shape = groupedItemShape(
                            index = index,
                            count = wallets.size,
                            outerRadius = 22.dp,
                            innerRadius = 8.dp,
                        ),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                draftIds = if (isSelected) {
                                    draftIds - wallet.id
                                } else {
                                    draftIds + wallet.id
                                }
                            },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(walletExpressiveShape(wallet.id, wallet.name))
                                    .background(token.container(isDark)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = token.accent(isDark),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Text(
                                text = wallet.localizedName(lang),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = null,
                            )
                        }
                    }
                }
            }
        }

        ApplyFilterButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onApply(draftIds)
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionSearchSheet(
    query: String,
    matchCount: Int,
    categories: List<Category>,
    wallets: List<Wallet>,
    sessionKey: Int,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = ValryThemeTokens.language
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val quickSuggestions = remember(categories, wallets, lang) {
        (categories.take(5).map { it.localizedName(lang) } + wallets.take(3).map { it.localizedName(lang) }).distinct()
    }

    LaunchedEffect(sessionKey) {
        delay(140L)
        runCatching { focusRequester.requestFocus() }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        FilterSheetHeader(
            title = tr("Cari Transaksi", "Search Transactions"),
            canReset = query.isNotBlank(),
            onReset = { onQueryChange("") },
        )

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            placeholder = {
                Text(tr("Cari catatan, kategori, atau dompet...", "Search notes, categories, or wallets..."))
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = tr("Hapus kata kunci", "Clear query"),
                        )
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    focusManager.clearFocus()
                    onClose()
                },
            ),
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        )

        if (quickSuggestions.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = tr("Pintasan Cepat", "Quick Filters"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    quickSuggestions.forEach { label ->
                        val selected = query.equals(label, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onQueryChange(if (selected) "" else label)
                            },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                        )
                    }
                }
            }
        }

        ApplyFilterButton(
            label = if (query.isBlank()) {
                tr("Tutup", "Close")
            } else {
                tr("Lihat $matchCount Hasil", "View $matchCount Results")
            },
            onClick = {
                focusManager.clearFocus()
                onClose()
            },
        )
    }
}
