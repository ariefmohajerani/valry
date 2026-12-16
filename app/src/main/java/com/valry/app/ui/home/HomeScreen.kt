package com.valry.app.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import com.valry.app.ui.home.components.CashflowSummaryHeader
import com.valry.app.ui.home.components.DailyTransactionSection

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onAddFirstTransaction: () -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onTransactionDeleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val bottomNavReserve = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 104.dp

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 12.dp,
            bottom = bottomNavReserve,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header_bar") {
            HomeTopBar(
                monthLabel = state.selectedMonthLabel,
                canAdvanceMonth = state.canAdvanceMonth,
                onPreviousMonth = viewModel::previousMonth,
                onNextMonth = viewModel::nextMonth,
            )
        }

        item(key = "cashflow_summary") {
            CashflowSummaryHeader(
                summary = state.summary,
                monthLabel = state.selectedMonthLabel,
            )
        }

        item(key = "filter_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChipsRow(
                    selectedFilter = state.typeFilter,
                    isSearchOpen = state.isSearchOpen,
                    onSelectFilter = viewModel::selectTypeFilter,
                    onToggleSearch = viewModel::toggleSearch,
                )

                AnimatedVisibility(
                    visible = state.isSearchOpen,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::updateSearchQuery,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Cari transaksi") },
                        placeholder = {
                            Text("Catatan atau kategori...")
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Bersihkan pencarian")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                    )
                }
            }
        }

        if (state.isLoading) {
            item(key = "loading_state") {
                JournalLoadingState()
            }
        } else if (state.dailyGroups.isEmpty()) {
            item(key = "empty_state") {
                JournalEmptyState(
                    hasAnyTransactionsInMonth = state.hasAnyTransactionsInMonth,
                    onAddClick = onAddFirstTransaction,
                    onLoadSampleData = viewModel::loadSampleData,
                    onClearFilters = {
                        viewModel.selectTypeFilter(null)
                        if (state.isSearchOpen) viewModel.toggleSearch()
                    },
                )
            }
        } else {
            items(
                items = state.dailyGroups,
                key = { group -> group.epochDay },
            ) { group ->
                DailyTransactionSection(
                    group = group,
                    onTransactionClick = onEditTransaction,
                    onDeleteTransaction = { tx ->
                        viewModel.deleteTransaction(tx)
                        onTransactionDeleted()
                    },
                )
            }
        }
    }
}

@Composable
private fun JournalLoadingState() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.5.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Memuat jurnal transaksi...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HomeTopBar(
    monthLabel: String,
    canAdvanceMonth: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = "Valry",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Jurnal keuangan harian",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .tactilePress(onClick = onPreviousMonth)
                        .semantics { role = Role.Button },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = "Bulan sebelumnya",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .tactilePress(enabled = canAdvanceMonth, onClick = onNextMonth)
                        .semantics { role = Role.Button },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Bulan berikutnya",
                        tint = if (canAdvanceMonth) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        },
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterChipsRow(
    selectedFilter: TransactionType?,
    isSearchOpen: Boolean,
    onSelectFilter: (TransactionType?) -> Unit,
    onToggleSearch: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterPillChip(
            label = "Semua",
            selected = selectedFilter == null,
            onClick = { onSelectFilter(null) },
        )
        FilterPillChip(
            label = "Pengeluaran",
            selected = selectedFilter == TransactionType.EXPENSE,
            onClick = { onSelectFilter(TransactionType.EXPENSE) },
        )
        FilterPillChip(
            label = "Pemasukan",
            selected = selectedFilter == TransactionType.INCOME,
            onClick = { onSelectFilter(TransactionType.INCOME) },
        )

        Spacer(modifier = Modifier.weight(1f))

        Surface(
            modifier = Modifier
                .size(44.dp)
                .tactilePress(onClick = onToggleSearch)
                .semantics { role = Role.Button },
            shape = CircleShape,
            color = if (isSearchOpen) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest
            },
            border = BorderStroke(
                1.dp,
                if (isSearchOpen) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                },
            ),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isSearchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = if (isSearchOpen) "Tutup pencarian" else "Cari transaksi",
                    tint = if (isSearchOpen) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun FilterPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .tactilePress(onClick = onClick)
            .semantics {
                role = Role.Tab
                this.selected = selected
            },
        shape = RoundedCornerShape(100.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = if (selected) {
            null
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
        },
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = 44.dp)
                .padding(horizontal = 14.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun JournalEmptyState(
    hasAnyTransactionsInMonth: Boolean,
    onAddClick: () -> Unit,
    onLoadSampleData: () -> Unit,
    onClearFilters: () -> Unit,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val containerColor = MaterialTheme.colorScheme.primaryContainer
    val outlineColor = MaterialTheme.colorScheme.outlineVariant

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, outlineColor.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Canvas(modifier = Modifier.size(84.dp)) {
                drawCircle(
                    color = containerColor.copy(alpha = 0.55f),
                    radius = size.minDimension * 0.45f,
                )
                drawRoundRect(
                    color = primaryColor.copy(alpha = 0.20f),
                    topLeft = Offset(size.width * 0.22f, size.height * 0.26f),
                    size = Size(size.width * 0.56f, size.height * 0.48f),
                    cornerRadius = CornerRadius(18f, 18f),
                )
                drawRoundRect(
                    color = primaryColor,
                    topLeft = Offset(size.width * 0.22f, size.height * 0.26f),
                    size = Size(size.width * 0.56f, size.height * 0.48f),
                    cornerRadius = CornerRadius(18f, 18f),
                    style = Stroke(width = 3.5f),
                )
                drawLine(
                    color = primaryColor,
                    start = Offset(size.width * 0.34f, size.height * 0.44f),
                    end = Offset(size.width * 0.66f, size.height * 0.44f),
                    strokeWidth = 3.5f,
                )
                drawLine(
                    color = primaryColor.copy(alpha = 0.6f),
                    start = Offset(size.width * 0.34f, size.height * 0.56f),
                    end = Offset(size.width * 0.54f, size.height * 0.56f),
                    strokeWidth = 3.5f,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (hasAnyTransactionsInMonth) {
                Text(
                    text = "Tidak ada transaksi yang cocok",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Coba ubah filter tipe atau kata kunci pencarian.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(16.dp))
                TextButton(
                    onClick = onClearFilters,
                    modifier = Modifier.heightIn(min = 44.dp),
                ) {
                    Text("Reset Filter")
                }
            } else {
                Text(
                    text = "Mulai catat arus kasmu",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Catat pengeluaran atau pemasukan pertamamu dalam hitungan detik.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onAddClick,
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = "Catat Transaksi Pertama",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = onLoadSampleData,
                    modifier = Modifier.heightIn(min = 44.dp),
                ) {
                    Text("Muat Contoh Data")
                }
            }
        }
    }
}
