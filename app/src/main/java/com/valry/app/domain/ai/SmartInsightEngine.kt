package com.valry.app.domain.ai

import com.valry.app.core.i18n.pick
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.ui.home.SpendingBrakeLevel
import kotlin.math.abs
import kotlin.math.roundToInt

object SmartInsightEngine {

    private fun fmt(amount: Long, hideAmounts: Boolean): String =
        if (hideAmounts) "Rp ••••••" else CurrencyFormatter.formatRupiah(amount)

    fun generateInsights(
        snapshot: FinancialAdvisorSnapshot,
        hideAmounts: Boolean = false,
    ): List<SmartInsightItem> {
        val lang = snapshot.language
        val items = mutableListOf<SmartInsightItem>()

        val urgentBill = snapshot.upcomingUnpaidBills.firstOrNull { it.daysUntilDue <= 3L }
        if (urgentBill != null) {
            val amountText = fmt(urgentBill.amount, hideAmounts)
            val item = when {
                urgentBill.daysUntilDue < 0L -> SmartInsightItem(
                    id = "urgent_bill_overdue",
                    badgeLabel = lang.pick("Jatuh Tempo", "Overdue"),
                    message = lang.pick(
                        "Tagihan ${urgentBill.title} ($amountText) sudah lewat ${abs(urgentBill.daysUntilDue)} hari. Segera cek pembayarannya.",
                        "Bill ${urgentBill.title} ($amountText) is ${abs(urgentBill.daysUntilDue)} day(s) overdue. Review payment soon.",
                    ),
                    tone = SmartInsightTone.ALERT,
                )
                urgentBill.daysUntilDue == 0L -> SmartInsightItem(
                    id = "urgent_bill_today",
                    badgeLabel = lang.pick("Tagihan Hari Ini", "Due Today"),
                    message = lang.pick(
                        "Tagihan ${urgentBill.title} sebesar $amountText jatuh tempo hari ini.",
                        "Bill ${urgentBill.title} for $amountText is due today.",
                    ),
                    tone = SmartInsightTone.ALERT,
                )
                else -> SmartInsightItem(
                    id = "urgent_bill_soon",
                    badgeLabel = lang.pick("Tagihan Dekat", "Bill Soon"),
                    message = lang.pick(
                        "Siapkan $amountText untuk ${urgentBill.title} yang jatuh tempo ${urgentBill.daysUntilDue} hari lagi.",
                        "Set aside $amountText for ${urgentBill.title}, due in ${urgentBill.daysUntilDue} day(s).",
                    ),
                    tone = SmartInsightTone.CAUTION,
                )
            }
            items.add(item)
        }

        val hasBrakeBaseline = snapshot.todaySafeLimit > 0L || snapshot.todayBrakeLevel == SpendingBrakeLevel.OVER_LIMIT
        if (hasBrakeBaseline && snapshot.todayBrakeLevel != SpendingBrakeLevel.SAFE) {
            val spentText = fmt(snapshot.todaySpent, hideAmounts)
            val limitText = fmt(snapshot.todaySafeLimit, hideAmounts)
            if (snapshot.todayBrakeLevel == SpendingBrakeLevel.OVER_LIMIT) {
                val excessText = fmt((snapshot.todaySpent - snapshot.todaySafeLimit).coerceAtLeast(0L), hideAmounts)
                items.add(
                    SmartInsightItem(
                        id = "today_brake_over",
                        badgeLabel = lang.pick("Rem Harian", "Daily Brake"),
                        message = lang.pick(
                            "Pengeluaran hari ini ($spentText) melewati batas aman $limitText sebesar $excessText.",
                            "Today's spending ($spentText) exceeded your $limitText daily safe limit by $excessText.",
                        ),
                        tone = SmartInsightTone.ALERT,
                    ),
                )
            } else {
                val remainingText = fmt((snapshot.todaySafeLimit - snapshot.todaySpent).coerceAtLeast(0L), hideAmounts)
                items.add(
                    SmartInsightItem(
                        id = "today_brake_caution",
                        badgeLabel = lang.pick("Rem Harian", "Daily Brake"),
                        message = lang.pick(
                            "Belanja hari ini sudah $spentText, tersisa ruang aman $remainingText.",
                            "Today's spending is $spentText, leaving $remainingText before hitting your daily limit.",
                        ),
                        tone = SmartInsightTone.CAUTION,
                    ),
                )
            }
        }

        if (snapshot.monthlyBudgetLimit > 0L) {
            val usedPct = ((snapshot.monthlyBudgetSpent.toDouble() * 100.0) / snapshot.monthlyBudgetLimit.toDouble())
                .roundToInt()
            if (snapshot.monthlyBudgetSpent > snapshot.monthlyBudgetLimit) {
                val excessText = fmt(snapshot.monthlyBudgetSpent - snapshot.monthlyBudgetLimit, hideAmounts)
                items.add(
                    SmartInsightItem(
                        id = "budget_exceeded",
                        badgeLabel = lang.pick("Anggaran", "Budget"),
                        message = lang.pick(
                            "Anggaran bulan ini sudah terpakai $usedPct% dan melewati batas $excessText.",
                            "Monthly budget usage reached $usedPct%, exceeding the limit by $excessText.",
                        ),
                        tone = SmartInsightTone.ALERT,
                    ),
                )
            } else if (usedPct >= 85) {
                val remainingText = fmt(snapshot.monthlyBudgetRemaining.coerceAtLeast(0L), hideAmounts)
                items.add(
                    SmartInsightItem(
                        id = "budget_caution",
                        badgeLabel = lang.pick("Anggaran", "Budget"),
                        message = lang.pick(
                            "Anggaran bulan ini sudah terpakai $usedPct% dengan sisa $remainingText untuk ${snapshot.remainingDaysInMonth} hari ke depan.",
                            "Monthly budget is $usedPct% used with $remainingText left for the next ${snapshot.remainingDaysInMonth} day(s).",
                        ),
                        tone = SmartInsightTone.CAUTION,
                    ),
                )
            }
        }

        val topCat = snapshot.topExpenseCategories.firstOrNull()
        if (snapshot.totalExpense > 0L && topCat != null) {
            val catAmountText = fmt(topCat.amount, hideAmounts)
            items.add(
                SmartInsightItem(
                    id = "dominant_category",
                    badgeLabel = lang.pick("Pos Terbesar", "Top Spend"),
                    message = lang.pick(
                        "${topCat.name} memimpin pengeluaran di angka $catAmountText (${topCat.percentage}%). Cek apakah ada porsi yang bisa dialihkan ke tabungan.",
                        "${topCat.name} leads your spending at $catAmountText (${topCat.percentage}%). Check if any of it can be trimmed for savings.",
                    ),
                    tone = SmartInsightTone.NEUTRAL,
                ),
            )
        }

        if (snapshot.previousSevenDayExpense > 0L) {
            val deltaPct = (((snapshot.rollingSevenDayExpense - snapshot.previousSevenDayExpense).toDouble() * 100.0) /
                snapshot.previousSevenDayExpense.toDouble()).roundToInt()
            val sevenDayText = fmt(snapshot.rollingSevenDayExpense, hideAmounts)
            if (deltaPct >= 20) {
                items.add(
                    SmartInsightItem(
                        id = "velocity_spike",
                        badgeLabel = lang.pick("Laju 7 Hari", "7-Day Pace"),
                        message = lang.pick(
                            "Pengeluaran 7 hari terakhir naik $deltaPct% ($sevenDayText) dibanding pekan sebelumnya.",
                            "Your 7-day spending rose $deltaPct% ($sevenDayText) compared to the previous week.",
                        ),
                        tone = SmartInsightTone.CAUTION,
                    ),
                )
            } else if (deltaPct <= -15) {
                items.add(
                    SmartInsightItem(
                        id = "velocity_improve",
                        badgeLabel = lang.pick("Laju 7 Hari", "7-Day Pace"),
                        message = lang.pick(
                            "Pengeluaran 7 hari terakhir turun ${abs(deltaPct)}% ($sevenDayText) dibanding pekan sebelumnya.",
                            "Your 7-day spending dropped ${abs(deltaPct)}% ($sevenDayText) versus the previous week.",
                        ),
                        tone = SmartInsightTone.POSITIVE,
                    ),
                )
            }
        }

        if (snapshot.totalIncome > 0L && snapshot.netBalance >= 0L && snapshot.savingsRatePercent >= 20) {
            val surplusText = fmt(snapshot.netBalance, hideAmounts)
            val openGoal = snapshot.activeGoals.firstOrNull { it.targetAmount > it.currentAmount }
            val goalSuffix = if (openGoal != null) {
                lang.pick(
                    "Sisihkan sebagian ke tujuan ${openGoal.title} (${openGoal.progressPercent}%).",
                    "Consider directing part of it to ${openGoal.title} (${openGoal.progressPercent}%).",
                )
            } else {
                lang.pick(
                    "Pertahankan rasio tabungan ini atau atur target di Perencanaan.",
                    "Maintain this savings cushion or allocate a goal in Planning.",
                )
            }
            items.add(
                SmartInsightItem(
                    id = "healthy_surplus",
                    badgeLabel = lang.pick("Surplus", "Healthy Net"),
                    message = lang.pick(
                        "Surplus $surplusText memberi rasio tabungan ${snapshot.savingsRatePercent}%. $goalSuffix",
                        "Net surplus of $surplusText gives a ${snapshot.savingsRatePercent}% savings rate. $goalSuffix",
                    ),
                    tone = SmartInsightTone.POSITIVE,
                ),
            )
        } else if (snapshot.totalIncome > 0L && snapshot.netBalance < 0L) {
            val deficitText = fmt(abs(snapshot.netBalance), hideAmounts)
            val reserveText = fmt(snapshot.totalWalletBalance, hideAmounts)
            items.add(
                SmartInsightItem(
                    id = "net_deficit",
                    badgeLabel = lang.pick("Defisit", "Net Deficit"),
                    message = lang.pick(
                        "Pengeluaran ${snapshot.periodLabel} melampaui pemasukan sebesar $deficitText. Saldo dompet saat ini $reserveText.",
                        "Expenses in ${snapshot.periodLabel} exceed income by $deficitText. Active wallet balance is $reserveText.",
                    ),
                    tone = SmartInsightTone.CAUTION,
                ),
            )
        }

        if (items.isEmpty()) {
            val reserveText = fmt(snapshot.totalWalletBalance, hideAmounts)
            items.add(
                SmartInsightItem(
                    id = "period_ready",
                    badgeLabel = lang.pick("Ringkas", "Summary"),
                    message = lang.pick(
                        "Belum ada pengeluaran tercatat pada ${snapshot.periodLabel}. Total saldo dompet aktif saat ini $reserveText.",
                        "No expenses recorded for ${snapshot.periodLabel} yet. Active wallet balance stands at $reserveText.",
                    ),
                    tone = SmartInsightTone.NEUTRAL,
                ),
            )
        }

        return items.take(3)
    }
}
