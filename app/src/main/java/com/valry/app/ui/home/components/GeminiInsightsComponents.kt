package com.valry.app.ui.home.components

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.valry.app.core.designsystem.component.ExpressiveSegmentedControl
import com.valry.app.core.designsystem.component.PrivacyAnimatedText
import com.valry.app.core.designsystem.component.PrivacyEyeToggleButton
import com.valry.app.core.designsystem.motion.BoundsHolder
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.i18n.pick
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.domain.ai.FinancialAdvisorSnapshot
import com.valry.app.domain.ai.GeminiAnalysisLens
import com.valry.app.domain.ai.GeminiAnalysisSource
import com.valry.app.domain.ai.SmartInsightItem
import com.valry.app.domain.ai.SmartInsightTone
import com.valry.app.ui.home.GeminiAnalysisStatus
import com.valry.app.ui.home.GeminiAnalysisUiState

private val RUPIAH_OR_PERCENT_REGEX = Regex("""[+-]?Rp\s?(?:[\d.,]+|\u2022+)|-?\d+%""")
private val RAW_RUPIAH_REGEX = Regex("""[+-]?Rp\s?[\d.,]+""")

fun maskFinancialFigures(rawText: String, hideAmounts: Boolean): String {
    if (!hideAmounts) return rawText
    return RAW_RUPIAH_REGEX.replace(rawText, "Rp \u2022\u2022\u2022\u2022\u2022\u2022")
}

fun highlightFinancialFigures(
    rawText: String,
    hideAmounts: Boolean,
    figureColor: Color,
): AnnotatedString {
    val safeText = maskFinancialFigures(rawText = rawText, hideAmounts = hideAmounts)
    return buildAnnotatedString {
        append(safeText)
        RUPIAH_OR_PERCENT_REGEX.findAll(safeText).forEach { match ->
            addStyle(
                style = SpanStyle(
                    color = figureColor,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                ),
                start = match.range.first,
                end = match.range.last + 1,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SmartInsightAndGeminiCard(
    insights: List<SmartInsightItem>,
    hideAmounts: Boolean,
    onOpenDeepAnalysis: (Rect?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (insights.isEmpty()) return

    val valryColors = ValryThemeTokens.colors
    val lang = ValryThemeTokens.language
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    var activeIndex by remember(insights.size) { mutableIntStateOf(0) }
    val safeIndex = activeIndex.coerceIn(0, insights.lastIndex)
    val currentInsight = insights[safeIndex]
    val ctaBounds = remember { BoundsHolder() }

    val topShape = RoundedCornerShape(
        topStart = 28.dp,
        topEnd = 28.dp,
        bottomStart = 8.dp,
        bottomEnd = 8.dp,
    )
    val bottomShape = RoundedCornerShape(
        topStart = 8.dp,
        topEnd = 8.dp,
        bottomStart = 28.dp,
        bottomEnd = 28.dp,
    )

    val (badgeBg, badgeFg) = when (currentInsight.tone) {
        SmartInsightTone.POSITIVE -> valryColors.positiveContainer to valryColors.positive
        SmartInsightTone.NEUTRAL -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        SmartInsightTone.CAUTION -> valryColors.warningContainer to valryColors.warning
        SmartInsightTone.ALERT -> valryColors.negativeContainer to valryColors.negative
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = MotionSpecs.gentleSpring()),
            shape = topShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(MaterialShapes.Cookie6Sided.toShape())
                                .background(badgeBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Insights,
                                contentDescription = null,
                                tint = badgeFg,
                                modifier = Modifier.size(16.dp),
                            )
                        }

                        Text(
                            text = "Smart Insight",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )

                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = badgeBg,
                        ) {
                            Text(
                                text = currentInsight.badgeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = badgeFg,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    if (insights.size > 1) {
                        val nextDesc = lang.pick("Lihat insight berikutnya", "Show next insight")
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .tactilePress(withHaptic = true) {
                                    activeIndex = (safeIndex + 1) % insights.size
                                }
                                .semantics {
                                    role = Role.Button
                                    contentDescription = nextDesc
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "${safeIndex + 1}/${insights.size}",
                                    style = ValryThemeTokens.numeric.labelMetric,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                AnimatedContent(
                    targetState = currentInsight,
                    transitionSpec = {
                        if (!animationsEnabled) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            (fadeIn(MotionSpecs.TabEffectsSpring) +
                                slideInHorizontally(MotionSpecs.PlacementSpring) { it / 8 })
                                .togetherWith(
                                    fadeOut(MotionSpecs.TabEffectsSpring) +
                                        slideOutHorizontally(MotionSpecs.PlacementSpring) { -it / 8 },
                                )
                                .using(SizeTransform(clip = false))
                        }
                    },
                    label = "smart_insight_cycle",
                ) { insight ->
                    val figureHighlightColor = MaterialTheme.colorScheme.primary
                    val highlighted = remember(insight.message, hideAmounts, figureHighlightColor) {
                        highlightFinancialFigures(
                            rawText = insight.message,
                            hideAmounts = hideAmounts,
                            figureColor = figureHighlightColor,
                        )
                    }
                    Text(
                        text = highlighted,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            lineHeight = 20.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        val ctaDesc = tr("Buka Deep Gemini Analysis", "Open Deep Gemini Analysis")
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .onGloballyPositioned { coords ->
                    ctaBounds.rect = coords.boundsInRoot()
                }
                .tactilePress(pressedScale = 0.985f, withHaptic = true) {
                    onOpenDeepAnalysis(ctaBounds.rect)
                }
                .semantics {
                    role = Role.Button
                    contentDescription = ctaDesc
                },
            shape = bottomShape,
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(MaterialShapes.Cookie9Sided.toShape())
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QueryStats,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Deep Gemini Analysis",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = tr(
                            "Bedah arus kas & langkah konkret",
                            "Cashflow diagnosis & concrete next step",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DeepGeminiAnalysisSheet(
    uiState: GeminiAnalysisUiState,
    snapshot: FinancialAdvisorSnapshot,
    hideAmounts: Boolean,
    onToggleHideAmounts: () -> Unit,
    onSelectLens: (GeminiAnalysisLens) -> Unit,
    onRefresh: () -> Unit,
    onOpenPlanning: () -> Unit,
    onClose: () -> Unit,
) {
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val lang = ValryThemeTokens.language
    val isBusy = uiState.status is GeminiAnalysisStatus.Loading ||
        uiState.status is GeminiAnalysisStatus.Streaming

    val sourceSubtitle = when (val s = uiState.status) {
        is GeminiAnalysisStatus.Ready -> when (s.source) {
            GeminiAnalysisSource.GEMINI_CLOUD -> "Firebase AI Logic · ${s.modelLabel}"
            GeminiAnalysisSource.LOCAL_CACHE -> "${tr("Cache perangkat", "Device cache")} · ${s.modelLabel}"
            GeminiAnalysisSource.LOCAL_DIAGNOSTIC -> tr("Diagnosis lokal terverifikasi", "Verified local diagnosis")
        }
        is GeminiAnalysisStatus.Streaming -> "Firebase AI Logic · ${s.modelLabel}"
        is GeminiAnalysisStatus.Loading -> "Firebase AI Logic · Spark"
        is GeminiAnalysisStatus.Idle, GeminiAnalysisStatus.EmptyLedger -> tr("Analisis keuangan personal", "Personal financial analysis")
    }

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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(MaterialShapes.Cookie9Sided.toShape())
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QueryStats,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Gemini Insights",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = sourceSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PrivacyEyeToggleButton(
                    isHidden = hideAmounts,
                    onToggle = onToggleHideAmounts,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )

                val refreshDesc = tr("Analisis ulang", "Refresh analysis")
                Surface(
                    modifier = Modifier
                        .size(44.dp)
                        .tactilePress(withHaptic = !isBusy) {
                            if (!isBusy) onRefresh()
                        }
                        .semantics {
                            role = Role.Button
                            contentDescription = refreshDesc
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isBusy) {
                        MaterialTheme.colorScheme.surfaceContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = if (isBusy) {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = valryColors.warningContainer,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = valryColors.warning,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(18.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = tr("Disclaimer Finansial AI", "AI Financial Disclaimer"),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = valryColors.warning,
                    )
                    Text(
                        text = tr(
                            "Analisis disusun oleh AI sebagai referensi informasi. Periksa kembali detail angka sebelum mengambil keputusan finansial.",
                            "Insights are generated by AI for informational purposes. Review details carefully before making financial decisions.",
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        ExpressiveSegmentedControl(
            items = GeminiAnalysisLens.entries,
            selectedItem = uiState.selectedLens,
            onItemSelected = onSelectLens,
            label = { lens -> lens.localizedLabel(lang) },
            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
            selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.fillMaxWidth(),
            horizontalPaddingDp = 4,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            SnapshotMetricPill(
                label = tr("Pemasukan", "Income"),
                visibleText = CurrencyFormatter.formatCompactRupiah(snapshot.totalIncome),
                hiddenText = "••••",
                hideAmounts = hideAmounts,
                accentColor = valryColors.positive,
                shape = RoundedCornerShape(
                    topStart = 18.dp,
                    bottomStart = 18.dp,
                    topEnd = 6.dp,
                    bottomEnd = 6.dp,
                ),
                modifier = Modifier.weight(1f),
            )
            SnapshotMetricPill(
                label = tr("Pengeluaran", "Expenses"),
                visibleText = CurrencyFormatter.formatCompactRupiah(snapshot.totalExpense),
                hiddenText = "••••",
                hideAmounts = hideAmounts,
                accentColor = valryColors.negative,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.weight(1f),
            )
            val ratePositive = snapshot.savingsRatePercent >= 0
            SnapshotMetricPill(
                label = if (snapshot.totalIncome > 0L) tr("Rasio Tabung", "Save Rate") else tr("Selisih", "Net"),
                visibleText = if (snapshot.totalIncome > 0L) {
                    "${snapshot.savingsRatePercent}%"
                } else {
                    CurrencyFormatter.formatSignedCompactRupiah(snapshot.netBalance)
                },
                hiddenText = if (snapshot.totalIncome > 0L) "${snapshot.savingsRatePercent}%" else "••••",
                hideAmounts = hideAmounts,
                accentColor = if (ratePositive) valryColors.positive else valryColors.negative,
                shape = RoundedCornerShape(
                    topStart = 6.dp,
                    bottomStart = 6.dp,
                    topEnd = 18.dp,
                    bottomEnd = 18.dp,
                ),
                modifier = Modifier.weight(1f),
            )
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = MotionSpecs.gentleSpring()),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                when (val status = uiState.status) {
                    is GeminiAnalysisStatus.EmptyLedger -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = tr(
                                    "Belum ada transaksi yang bisa dianalisis",
                                    "No transactions available to analyze yet",
                                ),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = tr(
                                    "Catat minimal satu pemasukan atau pengeluaran agar Gemini dan mesin lokal Valry bisa membedah arus kasmu.",
                                    "Log at least one income or expense so Gemini and Valry can analyze your cashflow.",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    is GeminiAnalysisStatus.Idle, is GeminiAnalysisStatus.Loading -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ContainedLoadingIndicator()
                            Text(
                                text = tr(
                                    "Menyusun analisis arus kas dari data terverifikasi...",
                                    "Drafting cashflow insights from verified figures...",
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    is GeminiAnalysisStatus.Streaming -> {
                        AnalysisParagraphsBlock(
                            rawText = status.text,
                            hideAmounts = hideAmounts,
                            figureColor = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = tr("Menulis lanjutan analisis...", "Streaming analysis..."),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    is GeminiAnalysisStatus.Ready -> {
                        if (!status.notice.isNullOrBlank()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = status.notice,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (status.source == GeminiAnalysisSource.LOCAL_DIAGNOSTIC) {
                                        TextButton(
                                            onClick = onRefresh,
                                            modifier = Modifier.heightIn(min = 44.dp),
                                        ) {
                                            Text(
                                                text = tr("Coba Cloud", "Retry Cloud"),
                                                style = MaterialTheme.typography.labelMedium,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        AnalysisParagraphsBlock(
                            rawText = status.text,
                            hideAmounts = hideAmounts,
                            figureColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FilledTonalButton(
                onClick = onOpenPlanning,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
                shape = RoundedCornerShape(20.dp),
            ) {
                Text(
                    text = tr("Atur Anggaran", "Manage Budget"),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
            }

            Button(
                onClick = onClose,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
                shape = RoundedCornerShape(20.dp),
            ) {
                Text(
                    text = tr("Selesai", "Done"),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SnapshotMetricPill(
    label: String,
    visibleText: String,
    hiddenText: String,
    hideAmounts: Boolean,
    accentColor: Color,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            PrivacyAnimatedText(
                visibleText = visibleText,
                hiddenText = hiddenText,
                isHidden = hideAmounts,
                style = ValryThemeTokens.numeric.titleMetric,
                color = accentColor,
            )
        }
    }
}

@Composable
private fun AnalysisParagraphsBlock(
    rawText: String,
    hideAmounts: Boolean,
    figureColor: Color,
) {
    val paragraphs = remember(rawText) {
        rawText.split(Regex("\n\\s*\n"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        paragraphs.forEach { paragraph ->
            val annotated = remember(paragraph, hideAmounts, figureColor) {
                highlightFinancialFigures(
                    rawText = paragraph,
                    hideAmounts = hideAmounts,
                    figureColor = figureColor,
                )
            }
            Text(
                text = annotated,
                style = MaterialTheme.typography.bodyLarge.copy(
                    lineHeight = 24.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
