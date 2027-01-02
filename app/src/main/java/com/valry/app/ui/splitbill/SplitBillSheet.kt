package com.valry.app.ui.splitbill

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.component.ExpressiveSegmentedControl
import com.valry.app.core.designsystem.component.NativeAmountInputCard
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.DEFAULT_GLASS_INTENSITY
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.groupedItemShape
import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.i18n.pick
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.domain.splitbill.SplitBillCalculator
import com.valry.app.domain.splitbill.SplitMode
import com.valry.app.domain.splitbill.SplitPersonInput
import com.valry.app.ui.wallet.LiquidGlassSheetSaveButton
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@Composable
fun SplitBillSheet(
    glassIntensity: Float = DEFAULT_GLASS_INTENSITY,
    initialTitle: String = "",
    initialTotalAmount: Long = 0L,
    onCopiedSummary: (String) -> Unit,
    onApplyMyShare: (myShareAmount: Long, suggestedNote: String) -> Unit,
) {
    val context = LocalContext.current
    val lang = ValryThemeTokens.language
    val isEn = lang == ValryLanguage.ENGLISH
    val numericType = ValryThemeTokens.numeric
    val sheetHazeState = rememberHazeState()

    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var splitMode by remember { mutableStateOf(SplitMode.EQUAL) }
    var equalTotal by remember(initialTotalAmount) { mutableLongStateOf(initialTotalAmount.coerceAtLeast(0L)) }
    var participantCount by remember { mutableIntStateOf(2) }
    var nextPersonId by remember { mutableIntStateOf(3) }
    var participants by remember(isEn, initialTotalAmount) {
        mutableStateOf(
            listOf(
                SplitPersonInput(id = 1, name = if (isEn) "You" else "Kamu", baseAmount = 0L, isMe = true),
                SplitPersonInput(id = 2, name = if (isEn) "Friend 1" else "Teman 1", baseAmount = 0L, isMe = false),
            ),
        )
    }

    var showExtras by remember { mutableStateOf(false) }
    var taxText by remember { mutableStateOf("") }
    var serviceText by remember { mutableStateOf("") }
    var discountAmount by remember { mutableLongStateOf(0L) }

    val taxPercent = remember(taxText) { SplitBillCalculator.parsePercent(taxText) }
    val servicePercent = remember(serviceText) { SplitBillCalculator.parsePercent(serviceText) }

    val result = remember(
        splitMode,
        equalTotal,
        participantCount,
        participants,
        taxPercent,
        servicePercent,
        discountAmount,
        lang,
    ) {
        when (splitMode) {
            SplitMode.EQUAL -> SplitBillCalculator.calculateEqual(
                totalBaseAmount = equalTotal,
                participantCount = participantCount,
                taxPercent = taxPercent,
                servicePercent = servicePercent,
                discountAmount = discountAmount,
                language = lang,
            )
            SplitMode.BY_PERSON -> SplitBillCalculator.calculateByPerson(
                participants = participants,
                taxPercent = taxPercent,
                servicePercent = servicePercent,
                discountAmount = discountAmount,
            )
        }
    }

    val resetAll = {
        title = ""
        equalTotal = 0L
        participantCount = 2
        nextPersonId = 3
        participants = listOf(
            SplitPersonInput(id = 1, name = if (isEn) "You" else "Kamu", baseAmount = 0L, isMe = true),
            SplitPersonInput(id = 2, name = if (isEn) "Friend 1" else "Teman 1", baseAmount = 0L, isMe = false),
        )
        taxText = ""
        serviceText = ""
        discountAmount = 0L
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .hazeSource(state = sheetHazeState)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 90.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = tr("Patungan / Split Bill", "Split Bill"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                IconButton(onClick = resetAll) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = tr("Reset hitungan", "Reset split"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 40) title = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(tr("Nama patungan (opsional)", "Split title (optional)")) },
                placeholder = { Text(tr("Misal: Makan siang, Ngopi, Kado", "e.g. Lunch, Coffee, Gift")) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )

            ExpressiveSegmentedControl(
                items = listOf(SplitMode.EQUAL, SplitMode.BY_PERSON),
                selectedItem = splitMode,
                onItemSelected = { splitMode = it },
                label = { mode ->
                    when (mode) {
                        SplitMode.EQUAL -> lang.pick("Bagi Rata", "Equal")
                        SplitMode.BY_PERSON -> lang.pick("Per Orang", "By Person")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            if (splitMode == SplitMode.EQUAL) {
                NativeAmountInputCard(
                    amount = equalTotal,
                    onAmountChange = { equalTotal = it },
                    label = tr("Total Tagihan", "Total Bill"),
                    amountColor = if (equalTotal > 0L) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    autoFocusOnAppear = false,
                    imeAction = ImeAction.Done,
                    showQuickIncrements = true,
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = tr("Jumlah Orang", "Participants"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = tr("Termasuk kamu", "Including you"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            val canMinus = participantCount > SplitBillCalculator.MIN_EQUAL_PARTICIPANTS
                            val canPlus = participantCount < SplitBillCalculator.MAX_EQUAL_PARTICIPANTS
                            val minusCd = tr("Kurangi orang", "Remove participant")
                            val plusCd = tr("Tambah orang", "Add participant")

                            Surface(
                                modifier = Modifier
                                    .size(44.dp)
                                    .tactilePress(
                                        enabled = canMinus,
                                        withHaptic = true,
                                        onClick = { participantCount -= 1 },
                                    )
                                    .semantics {
                                        role = Role.Button
                                        contentDescription = minusCd
                                    },
                                shape = CircleShape,
                                color = if (canMinus) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = null,
                                        tint = if (canMinus) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                        },
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }

                            Text(
                                text = tr("$participantCount orang", "$participantCount"),
                                style = numericType.titleMetric,
                                color = MaterialTheme.colorScheme.onSurface,
                            )

                            Surface(
                                modifier = Modifier
                                    .size(44.dp)
                                    .tactilePress(
                                        enabled = canPlus,
                                        withHaptic = true,
                                        onClick = { participantCount += 1 },
                                    )
                                    .semantics {
                                        role = Role.Button
                                        contentDescription = plusCd
                                    },
                                shape = CircleShape,
                                color = if (canPlus) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = if (canPlus) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                        },
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    participants.forEachIndexed { idx, person ->
                        val formattedAmt = if (person.baseAmount > 0L) {
                            CurrencyFormatter.formatGroupedNumber(person.baseAmount)
                        } else {
                            ""
                        }
                        val amtField = TextFieldValue(
                            text = formattedAmt,
                            selection = TextRange(formattedAmt.length),
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = groupedItemShape(idx, participants.size),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (person.isMe) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerHigh
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = if (person.isMe) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(18.dp),
                                    )
                                }

                                OutlinedTextField(
                                    value = person.name,
                                    onValueChange = { nextName ->
                                        if (nextName.length <= 24) {
                                            participants = participants.map {
                                                if (it.id == person.id) it.copy(name = nextName) else it
                                            }
                                        }
                                    },
                                    enabled = !person.isMe,
                                    singleLine = true,
                                    placeholder = { Text(tr("Nama", "Name")) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                    ),
                                )

                                OutlinedTextField(
                                    value = amtField,
                                    onValueChange = { nextVal ->
                                        val parsed = CurrencyFormatter.parseDigitsToAmount(nextVal.text)
                                        participants = participants.map {
                                            if (it.id == person.id) it.copy(baseAmount = parsed) else it
                                        }
                                    },
                                    prefix = {
                                        Text(
                                            text = "Rp ",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    },
                                    placeholder = { Text("0") },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Next,
                                    ),
                                    modifier = Modifier.weight(1.05f),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    ),
                                )

                                if (!person.isMe && participants.size > 2) {
                                    IconButton(
                                        onClick = {
                                            participants = participants.filterNot { it.id == person.id }
                                        },
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = tr("Hapus ${person.name}", "Remove ${person.name}"),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (participants.size < SplitBillCalculator.MAX_NAMED_PARTICIPANTS) {
                    FilledTonalButton(
                        onClick = {
                            val friendNumber = participants.size
                            participants = participants + SplitPersonInput(
                                id = nextPersonId,
                                name = if (isEn) "Friend $friendNumber" else "Teman $friendNumber",
                                baseAmount = 0L,
                                isMe = false,
                            )
                            nextPersonId += 1
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("Tambah Orang", "Add Person"))
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .tactilePress(withHaptic = true) { showExtras = !showExtras }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val hasExtras = taxPercent > 0.0 || servicePercent > 0.0 || discountAmount > 0L
                        Text(
                            text = if (hasExtras) {
                                tr("Pajak, Service & Diskon (Aktif)", "Tax, Service & Discount (Active)")
                            } else {
                                tr("Pajak, Service & Diskon (Opsional)", "Tax, Service & Discount (Optional)")
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Icon(
                            imageVector = if (showExtras) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    AnimatedVisibility(
                        visible = showExtras,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            val quickPresets = listOf(
                                Triple("PPN 11%", "11", null),
                                Triple("PB1 10%", "10", null),
                                Triple("Service 5%", null, "5"),
                                Triple("Reset", "", ""),
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                contentPadding = PaddingValues(horizontal = 2.dp),
                            ) {
                                items(quickPresets, key = { it.first }) { (label, taxPreset, srvPreset) ->
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .tactilePress(withHaptic = true) {
                                                if (label == "Reset") {
                                                    taxText = ""
                                                    serviceText = ""
                                                    discountAmount = 0L
                                                } else {
                                                    if (taxPreset != null) taxText = taxPreset
                                                    if (srvPreset != null) serviceText = srvPreset
                                                }
                                            },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedTextField(
                                    value = taxText,
                                    onValueChange = { next ->
                                        if (next.length <= 5 && next.all { it.isDigit() || it == '.' || it == ',' }) {
                                            taxText = next
                                        }
                                    },
                                    label = { Text(tr("Pajak %", "Tax %")) },
                                    placeholder = { Text("0") },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                )
                                OutlinedTextField(
                                    value = serviceText,
                                    onValueChange = { next ->
                                        if (next.length <= 5 && next.all { it.isDigit() || it == '.' || it == ',' }) {
                                            serviceText = next
                                        }
                                    },
                                    label = { Text("Service %") },
                                    placeholder = { Text("0") },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                )
                            }

                            val discText = if (discountAmount > 0L) CurrencyFormatter.formatGroupedNumber(discountAmount) else ""
                            OutlinedTextField(
                                value = TextFieldValue(discText, TextRange(discText.length)),
                                onValueChange = { next ->
                                    discountAmount = CurrencyFormatter.parseDigitsToAmount(next.text)
                                },
                                label = { Text(tr("Diskon / Voucher (Rp)", "Discount / Voucher (Rp)")) },
                                prefix = { Text("Rp ") },
                                placeholder = { Text("0") },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = tr("Porsimu", "Your Share"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = CurrencyFormatter.formatRupiah(result.myShareAmount),
                                style = numericType.titleMetric.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = tr("Total Tagihan", "Grand Total"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = CurrencyFormatter.formatRupiah(result.grandTotal),
                                style = numericType.bodyMetric.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    if (result.grandTotal > 0L) {
                        Spacer(modifier = Modifier.height(2.dp))
                        result.shares.forEach { share ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = share.name,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (share.isMe) FontWeight.Bold else FontWeight.Normal,
                                    ),
                                    color = if (share.isMe) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = CurrencyFormatter.formatRupiah(share.finalAmount),
                                    style = numericType.labelMetric,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        FilledTonalButton(
                            onClick = {
                                val summary = SplitBillCalculator.formatShareSummary(
                                    title = title,
                                    result = result,
                                    language = lang,
                                )
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Valry Split Bill", summary))
                                onCopiedSummary(summary)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tr("Salin Ringkasan untuk WhatsApp", "Copy Summary for WhatsApp"),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        LiquidGlassSheetSaveButton(
            text = if (result.myShareAmount > 0L) {
                tr(
                    "Catat Porsiku (${CurrencyFormatter.formatRupiah(result.myShareAmount)})",
                    "Log My Share (${CurrencyFormatter.formatRupiah(result.myShareAmount)})",
                )
            } else {
                tr("Masukkan Nominal Tagihan", "Enter Bill Amount")
            },
            enabled = result.myShareAmount > 0L,
            hazeState = sheetHazeState,
            glassIntensity = glassIntensity,
            onClick = {
                if (result.myShareAmount > 0L) {
                    onApplyMyShare(
                        result.myShareAmount,
                        SplitBillCalculator.buildExpenseNote(
                            title = title,
                            participantCount = result.shares.size,
                            language = lang,
                        ),
                    )
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.dp, vertical = 14.dp),
        )
    }
}
