package com.valry.app

import androidx.compose.ui.graphics.Color
import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.data.repository.GeminiFinancialAdvisorRepository
import com.valry.app.data.repository.GeminiStreamDataSource
import com.valry.app.data.repository.GeminiStreamEvent
import com.valry.app.data.repository.InMemoryAdvisorCacheStore
import com.valry.app.domain.ai.BillFact
import com.valry.app.domain.ai.CategoryFact
import com.valry.app.domain.ai.FinancialAdvisorSnapshot
import com.valry.app.domain.ai.FinancialPromptBuilder
import com.valry.app.domain.ai.GeminiAnalysisLens
import com.valry.app.domain.ai.GeminiAnalysisSource
import com.valry.app.domain.ai.GoalFact
import com.valry.app.domain.ai.SmartInsightEngine
import com.valry.app.domain.ai.SmartInsightTone
import com.valry.app.domain.model.AnalyticsPeriod
import com.valry.app.ui.home.SpendingBrakeLevel
import com.valry.app.ui.home.components.highlightFinancialFigures
import com.valry.app.ui.home.components.maskFinancialFigures
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.UnknownHostException

class SmartInsightAndAdvisorTest {

    private fun sampleSnapshot(
        language: ValryLanguage = ValryLanguage.INDONESIAN,
    ): FinancialAdvisorSnapshot = FinancialAdvisorSnapshot(
        userNickname = "Arief",
        language = language,
        period = AnalyticsPeriod.MONTH,
        periodLabel = "Desember 2026",
        todayDateLabel = "18 Desember 2026",
        remainingDaysInMonth = 13,
        totalIncome = 10_000_000L,
        totalExpense = 6_000_000L,
        netBalance = 4_000_000L,
        savingsRatePercent = 40,
        dailyAverageExpense = 333_333L,
        totalWalletBalance = 12_500_000L,
        activeWalletCount = 3,
        todaySpent = 500_000L,
        todaySafeLimit = 350_000L,
        todayBrakeLevel = SpendingBrakeLevel.OVER_LIMIT,
        monthlyBudgetLimit = 7_000_000L,
        monthlyBudgetSpent = 6_000_000L,
        monthlyBudgetRemaining = 1_000_000L,
        rollingSevenDayExpense = 2_400_000L,
        previousSevenDayExpense = 1_800_000L,
        topExpenseCategories = listOf(
            CategoryFact(name = "Belanja Harian", amount = 2_880_000L, percentage = 48, transactionCount = 9),
            CategoryFact(name = "Makan & Minum", amount = 1_500_000L, percentage = 25, transactionCount = 15),
        ),
        upcomingUnpaidBills = listOf(
            BillFact(title = "Internet Rumah", amount = 450_000L, daysUntilDue = 1L),
        ),
        activeGoals = listOf(
            GoalFact(title = "Dana Darurat", currentAmount = 6_000_000L, targetAmount = 10_000_000L, progressPercent = 60),
        ),
        hasAnyTransactionsInLedger = true,
    )

    @Test
    fun smartInsight_prioritizesAlertsTranslatesAndMasksPrivacy() {
        val idSnapshot = sampleSnapshot().withPresentation(
            displayName = "Arief",
            language = ValryLanguage.INDONESIAN,
            localizedPeriodLabel = "Desember 2026",
            todayDateLabel = "18 Desember 2026",
        )
        val visibleInsights = SmartInsightEngine.generateInsights(idSnapshot, hideAmounts = false)
        assertTrue(visibleInsights.isNotEmpty())
        assertEquals("urgent_bill_soon", visibleInsights.first().id)
        assertTrue(visibleInsights.any { it.id == "today_brake_over" && it.tone == SmartInsightTone.ALERT })
        assertTrue(visibleInsights.any { it.id == "budget_caution" })

        val hiddenInsights = SmartInsightEngine.generateInsights(idSnapshot, hideAmounts = true)
        assertTrue(hiddenInsights.isNotEmpty())
        assertTrue(hiddenInsights.all { !it.message.contains("Rp 450.000") })
        assertTrue(hiddenInsights.any { it.message.contains("Rp \u2022\u2022\u2022\u2022\u2022\u2022") })

        val enSnapshot = sampleSnapshot(language = ValryLanguage.ENGLISH)
            .copy(
                upcomingUnpaidBills = emptyList(),
                todayBrakeLevel = SpendingBrakeLevel.SAFE,
                monthlyBudgetLimit = 0L,
            )
            .withPresentation(
                displayName = "Arief",
                language = ValryLanguage.ENGLISH,
                localizedPeriodLabel = "December 2026",
                todayDateLabel = "December 18, 2026",
            )
        val enInsights = SmartInsightEngine.generateInsights(enSnapshot, hideAmounts = false)
        assertTrue(enInsights.any { it.id == "dominant_category" && it.message.startsWith("Groceries") })
    }

    @Test
    fun snapshotFingerprint_deterministicAndSensitiveToChanges() {
        val base = sampleSnapshot()
        val fp1 = base.fingerprint(GeminiAnalysisLens.CASHFLOW_HEALTH)
        val fp2 = base.fingerprint(GeminiAnalysisLens.CASHFLOW_HEALTH)
        assertEquals(fp1, fp2)
        assertEquals(64, fp1.length)

        val differentLens = base.fingerprint(GeminiAnalysisLens.SPENDING_TRIM)
        val differentSpend = base.copy(totalExpense = 6_100_000L).fingerprint(GeminiAnalysisLens.CASHFLOW_HEALTH)
        val differentLang = base.copy(language = ValryLanguage.ENGLISH).fingerprint(GeminiAnalysisLens.CASHFLOW_HEALTH)

        assertNotEquals(fp1, differentLens)
        assertNotEquals(fp1, differentSpend)
        assertNotEquals(fp1, differentLang)
    }

    @Test
    fun repository_cascadesModelsCachesAndEnforcesRefreshCooldown() = runBlocking {
        var nowMillis = 100_000L
        var networkCalls = 0
        val cache = InMemoryAdvisorCacheStore()
        val source = GeminiStreamDataSource { modelName, _, _ ->
            networkCalls++
            when (modelName) {
                "model-primary" -> flow { throw IllegalStateException("429 RESOURCE_EXHAUSTED") }
                "model-fallback" -> flowOf(
                    "Halo Arief, surplus Rp 4.000.000 memberi rasio 40%. ",
                    "\u2014 tetap aman.\n\nParagraf kedua fokus Belanja.\n\nLangkah konkret minggu ini: sisihkan Rp 500.000.",
                )
                else -> flowOf("unexpected")
            }
        }
        val repo = GeminiFinancialAdvisorRepository(
            streamDataSource = source,
            cacheStore = cache,
            clock = { nowMillis },
            models = listOf("model-primary", "model-fallback"),
        )
        val snapshot = sampleSnapshot()

        val firstEvents = repo.observeAnalysis(
            snapshot = snapshot,
            lens = GeminiAnalysisLens.CASHFLOW_HEALTH,
            forceRefresh = false,
        ).toList()

        assertEquals(2, networkCalls)
        assertTrue(firstEvents.any { it is GeminiStreamEvent.Partial })
        val completed1 = firstEvents.last() as GeminiStreamEvent.Completed
        assertEquals(GeminiAnalysisSource.GEMINI_CLOUD, completed1.source)
        assertEquals("model-fallback", completed1.modelLabel)
        assertFalse(completed1.text.contains('\u2014'))

        // Re-opening same snapshot + lens hits zero-cost local cache
        val cachedEvents = repo.observeAnalysis(
            snapshot = snapshot,
            lens = GeminiAnalysisLens.CASHFLOW_HEALTH,
            forceRefresh = false,
        ).toList()
        assertEquals(2, networkCalls)
        assertEquals(1, cachedEvents.size)
        val completedCached = cachedEvents.single() as GeminiStreamEvent.Completed
        assertEquals(GeminiAnalysisSource.LOCAL_CACHE, completedCached.source)

        // Refresh within 15s returns cached report with polite cooldown notice
        nowMillis += 5_000L
        val cooldownEvents = repo.observeAnalysis(
            snapshot = snapshot,
            lens = GeminiAnalysisLens.CASHFLOW_HEALTH,
            forceRefresh = true,
        ).toList()
        assertEquals(2, networkCalls)
        val completedCooldown = cooldownEvents.single() as GeminiStreamEvent.Completed
        assertEquals(GeminiAnalysisSource.LOCAL_CACHE, completedCooldown.source)
        assertNotNull(completedCooldown.notice)

        // After 15s cooldown, manual refresh calls cloud again
        nowMillis += 15_000L
        val refreshedEvents = repo.observeAnalysis(
            snapshot = snapshot,
            lens = GeminiAnalysisLens.CASHFLOW_HEALTH,
            forceRefresh = true,
        ).toList()
        assertEquals(4, networkCalls)
        assertEquals(GeminiAnalysisSource.GEMINI_CLOUD, (refreshedEvents.last() as GeminiStreamEvent.Completed).source)
    }

    @Test
    fun repository_fallsBackToLocalDiagnosticOnQuotaOrOfflineError() = runBlocking {
        val snapshot = sampleSnapshot()

        val quotaRepo = GeminiFinancialAdvisorRepository(
            streamDataSource = GeminiStreamDataSource { _, _, _ ->
                flow { throw IllegalStateException("HTTP 429 quota exceeded") }
            },
            cacheStore = InMemoryAdvisorCacheStore(),
            models = listOf("model-a", "model-b"),
        )
        val quotaResult = quotaRepo.observeAnalysis(snapshot, GeminiAnalysisLens.SPENDING_TRIM)
            .toList()
            .single() as GeminiStreamEvent.Completed
        assertEquals(GeminiAnalysisSource.LOCAL_DIAGNOSTIC, quotaResult.source)
        assertTrue(quotaResult.notice.orEmpty().contains("Kuota", ignoreCase = true))
        assertEquals(3, quotaResult.text.split("\n\n").size)
        assertTrue(quotaResult.text.contains("Arief"))
        assertFalse(quotaResult.text.contains('\u2014'))
        assertFalse(quotaResult.text.contains('\u2013'))

        val offlineRepo = GeminiFinancialAdvisorRepository(
            streamDataSource = GeminiStreamDataSource { _, _, _ ->
                flow { throw UnknownHostException("Unable to resolve host") }
            },
            cacheStore = InMemoryAdvisorCacheStore(),
            models = listOf("model-a"),
        )
        val offlineResult = offlineRepo.observeAnalysis(
            snapshot.copy(language = ValryLanguage.ENGLISH),
            GeminiAnalysisLens.SAVINGS_GOALS,
        ).toList().single() as GeminiStreamEvent.Completed
        assertEquals(GeminiAnalysisSource.LOCAL_DIAGNOSTIC, offlineResult.source)
        assertTrue(offlineResult.notice.orEmpty().contains("internet", ignoreCase = true))
        assertEquals(3, offlineResult.text.split("\n\n").size)
    }

    @Test
    fun sanitizerAndHighlighter_stripDashesAndHighlightMaskedFigures() {
        val cleaned = FinancialPromptBuilder.sanitizeAiText(
            "Arus kas \u2014 stabil \u2013 bagus\n\n\nLanjutkan tabungan.",
        )
        assertFalse(cleaned.contains('\u2014'))
        assertFalse(cleaned.contains('\u2013'))
        assertEquals("Arus kas, stabil, bagus\n\nLanjutkan tabungan.", cleaned)

        val rawLine = "Pengeluaran Rp 5.000.000 (42%) masih aman."
        val maskedLine = maskFinancialFigures(rawLine, hideAmounts = true)
        assertFalse(maskedLine.contains("5.000.000"))
        assertTrue(maskedLine.contains("Rp \u2022\u2022\u2022\u2022\u2022\u2022"))
        assertTrue(maskedLine.contains("42%"))

        val visibleStyled = highlightFinancialFigures(rawLine, hideAmounts = false, figureColor = Color(0xFF44538F))
        val maskedStyled = highlightFinancialFigures(rawLine, hideAmounts = true, figureColor = Color(0xFF44538F))
        assertEquals(2, visibleStyled.spanStyles.size)
        assertEquals(2, maskedStyled.spanStyles.size)
    }

    @Test
    fun repository_shortCircuitsModelCascadeOnAppCheckErrorAndSurfacesNotice() = runBlocking {
        var invocationCount = 0
        val repo = GeminiFinancialAdvisorRepository(
            streamDataSource = GeminiStreamDataSource { _, _, _ ->
                invocationCount++
                flow { throw IllegalStateException("HTTP 401 Firebase App Check token is invalid.") }
            },
            cacheStore = InMemoryAdvisorCacheStore(),
            models = listOf("model-1", "model-2", "model-3", "model-4"),
        )
        val result = repo.observeAnalysis(
            snapshot = sampleSnapshot(),
            lens = GeminiAnalysisLens.CASHFLOW_HEALTH,
        ).toList().single() as GeminiStreamEvent.Completed

        assertEquals(1, invocationCount)
        assertEquals(GeminiAnalysisSource.LOCAL_DIAGNOSTIC, result.source)
        assertTrue(result.notice.orEmpty().contains("App Check"))
        assertEquals(3, result.text.split("\n\n").size)
        assertFalse(result.text.contains('\u2014'))
        assertFalse(result.text.contains('\u2013'))
    }
}
