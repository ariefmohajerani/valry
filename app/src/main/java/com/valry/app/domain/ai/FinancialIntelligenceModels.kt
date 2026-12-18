package com.valry.app.domain.ai

import androidx.compose.runtime.Immutable
import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.i18n.englishCategoryAliasOrNull
import com.valry.app.core.i18n.pick
import com.valry.app.domain.model.AnalyticsPeriod
import com.valry.app.ui.home.SpendingBrakeLevel
import java.security.MessageDigest

enum class SmartInsightTone {
    POSITIVE,
    NEUTRAL,
    CAUTION,
    ALERT,
}

@Immutable
data class SmartInsightItem(
    val id: String,
    val badgeLabel: String,
    val message: String,
    val tone: SmartInsightTone,
)

enum class GeminiAnalysisLens {
    CASHFLOW_HEALTH,
    SPENDING_TRIM,
    SAVINGS_GOALS,
    ;

    fun localizedLabel(lang: ValryLanguage): String = when (this) {
        CASHFLOW_HEALTH -> lang.pick("Arus Kas", "Cashflow")
        SPENDING_TRIM -> lang.pick("Audit Hemat", "Trim Spend")
        SAVINGS_GOALS -> lang.pick("Strategi Tabung", "Savings")
    }
}

enum class GeminiAnalysisSource {
    GEMINI_CLOUD,
    LOCAL_CACHE,
    LOCAL_DIAGNOSTIC,
}

@Immutable
data class CategoryFact(
    val name: String,
    val amount: Long,
    val percentage: Int,
    val transactionCount: Int,
)

@Immutable
data class BillFact(
    val title: String,
    val amount: Long,
    val daysUntilDue: Long,
)

@Immutable
data class GoalFact(
    val title: String,
    val currentAmount: Long,
    val targetAmount: Long,
    val progressPercent: Int,
)

@Immutable
data class FinancialAdvisorSnapshot(
    val userNickname: String = "",
    val language: ValryLanguage = ValryLanguage.INDONESIAN,
    val period: AnalyticsPeriod = AnalyticsPeriod.MONTH,
    val periodLabel: String = "",
    val todayDateLabel: String = "",
    val remainingDaysInMonth: Int = 1,
    val totalIncome: Long = 0L,
    val totalExpense: Long = 0L,
    val netBalance: Long = 0L,
    val savingsRatePercent: Int = 0,
    val dailyAverageExpense: Long = 0L,
    val totalWalletBalance: Long = 0L,
    val activeWalletCount: Int = 0,
    val todaySpent: Long = 0L,
    val todaySafeLimit: Long = 0L,
    val todayBrakeLevel: SpendingBrakeLevel = SpendingBrakeLevel.SAFE,
    val monthlyBudgetLimit: Long = 0L,
    val monthlyBudgetSpent: Long = 0L,
    val monthlyBudgetRemaining: Long = 0L,
    val rollingSevenDayExpense: Long = 0L,
    val previousSevenDayExpense: Long = 0L,
    val topExpenseCategories: List<CategoryFact> = emptyList(),
    val upcomingUnpaidBills: List<BillFact> = emptyList(),
    val activeGoals: List<GoalFact> = emptyList(),
    val hasAnyTransactionsInLedger: Boolean = false,
) {
    fun withPresentation(
        displayName: String,
        language: ValryLanguage,
        localizedPeriodLabel: String,
        todayDateLabel: String,
    ): FinancialAdvisorSnapshot {
        val cleanName = displayName.trim().ifEmpty {
            language.pick("Sahabat Valry", "Valry Friend")
        }
        val localizedCategories = if (language == ValryLanguage.ENGLISH) {
            topExpenseCategories.map { cat ->
                cat.copy(name = englishCategoryAliasOrNull(cat.name) ?: cat.name)
            }
        } else {
            topExpenseCategories
        }
        return copy(
            userNickname = cleanName,
            language = language,
            periodLabel = localizedPeriodLabel.ifBlank { periodLabel },
            todayDateLabel = todayDateLabel.ifBlank { this.todayDateLabel },
            topExpenseCategories = localizedCategories,
        )
    }

    fun fingerprint(lens: GeminiAnalysisLens): String {
        val raw = buildString {
            append(language.code).append('|')
            append(lens.name).append('|')
            append(userNickname.trim()).append('|')
            append(period.name).append('|')
            append(remainingDaysInMonth).append('|')
            append(totalIncome).append('|')
            append(totalExpense).append('|')
            append(netBalance).append('|')
            append(savingsRatePercent).append('|')
            append(dailyAverageExpense).append('|')
            append(totalWalletBalance).append('|')
            append(activeWalletCount).append('|')
            append(todaySpent).append('|')
            append(todaySafeLimit).append('|')
            append(todayBrakeLevel.name).append('|')
            append(monthlyBudgetLimit).append('|')
            append(monthlyBudgetSpent).append('|')
            append(monthlyBudgetRemaining).append('|')
            append(rollingSevenDayExpense).append('|')
            append(previousSevenDayExpense).append('|')
            append(hasAnyTransactionsInLedger).append('|')
            topExpenseCategories.forEach { cat ->
                append(cat.name).append(':').append(cat.amount).append(':').append(cat.percentage).append(';')
            }
            append('|')
            upcomingUnpaidBills.forEach { bill ->
                append(bill.title).append(':').append(bill.amount).append(':').append(bill.daysUntilDue).append(';')
            }
            append('|')
            activeGoals.forEach { goal ->
                append(goal.title).append(':').append(goal.currentAmount).append(':').append(goal.targetAmount).append(';')
            }
        }
        val bytes = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return bytes.joinToString(separator = "") { "%02x".format(it) }
    }
}
