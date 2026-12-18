package com.valry.app.domain.ai

import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.util.CurrencyFormatter

object FinancialPromptBuilder {

    fun sanitizeAiText(raw: String): String {
        return raw
            .replace(" \u2014 ", ", ")
            .replace(" \u2013 ", ", ")
            .replace("\u2014", ", ")
            .replace("\u2013", "-")
            .replace("\r\n", "\n")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    fun buildSystemInstruction(language: ValryLanguage): String {
        return if (language == ValryLanguage.ENGLISH) {
            """
            You are Valry's personal financial analyst. Write in warm, direct, clear English.
            Strict rules:
            1. Use ONLY the pre-computed Rupiah (Rp) numbers, percentages, category names, bills, and goals given in the user data block. Never invent numbers, alter digits, or perform arithmetic that contradicts the data.
            2. Output plain prose in 3 concise paragraphs separated by a blank line. Do not use markdown headings (#), bullet lists, numbered lists, emoji, decorative stars, em dashes, or vague hype words.
            3. Paragraph 1: Greet the user by name ("Hi <Name>,") and summarize net cashflow health (income, expenses, net balance, and savings rate vs 20% benchmark).
            4. Paragraph 2: Give one sharp observation tailored to the requested Analysis Lens using their top category, daily brake/budget pace, upcoming bills, or active savings goal.
            5. Paragraph 3: Start with "Concrete step this week:" and state one specific, practical action with an exact Rupiah target derived from the provided surplus, budget margin, or top expense category.
            """.trimIndent()
        } else {
            """
            Kamu adalah analis keuangan pribadi untuk aplikasi Valry. Tulis dalam bahasa Indonesia yang hangat, lugas, dan jelas.
            Aturan ketat:
            1. Gunakan HANYA angka Rupiah (Rp), persentase, nama kategori, tagihan, dan tujuan tabungan yang sudah terhitung di blok data. Dilarang mengarang angka atau mengubah digit yang ada.
            2. Tulis prosa biasa dalam 3 paragraf ringkas yang dipisahkan baris kosong. Jangan memakai heading markdown (#), daftar poin, nomor urut, emoji, bintang dekoratif, tanda pisah em dash, atau kata promosi berlebihan.
            3. Paragraf 1: Sapa pengguna dengan namanya ("Halo <Nama>,") dan simpulkan kondisi arus kas (pemasukan, pengeluaran, selisih bersih, dan rasio tabungan terhadap patokan 20%).
            4. Paragraf 2: Berikan satu pengamatan tajam sesuai Lensa Analisis yang diminta berdasarkan kategori pengeluaran terbesar, batas aman harian/anggaran, tagihan jatuh tempo, atau progres tujuan tabungan.
            5. Paragraf 3: Awali dengan "Langkah konkret minggu ini:" dan tulis satu tindakan nyata yang terukur dengan nominal Rupiah spesifik berdasarkan surplus, sisa anggaran, atau pos pengeluaran terbesar.
            """.trimIndent()
        }
    }

    fun buildUserPrompt(
        snapshot: FinancialAdvisorSnapshot,
        lens: GeminiAnalysisLens,
    ): String {
        val lensDirective = when (lens) {
            GeminiAnalysisLens.CASHFLOW_HEALTH -> if (snapshot.language == ValryLanguage.ENGLISH) {
                "Focus on overall cashflow balance, daily spend pace, and end-of-month sustainability."
            } else {
                "Fokus pada keseimbangan arus kas keseluruhan, laju belanja harian, dan daya tahan sampai akhir bulan."
            }
            GeminiAnalysisLens.SPENDING_TRIM -> if (snapshot.language == ValryLanguage.ENGLISH) {
                "Focus on dominant expense categories, recent 7-day pace changes, and where to trim waste cleanly."
            } else {
                "Fokus pada pos pengeluaran terbesar, pergerakan belanja 7 hari terakhir, dan area yang paling masuk akal untuk dihemat."
            }
            GeminiAnalysisLens.SAVINGS_GOALS -> if (snapshot.language == ValryLanguage.ENGLISH) {
                "Focus on protecting surplus, reserving for upcoming bills, and funding active saving goals."
            } else {
                "Fokus pada pengamanan surplus, mencadangkan tagihan mendesak, dan mengisi tujuan tabungan aktif."
            }
        }

        val categoriesText = if (snapshot.topExpenseCategories.isEmpty()) {
            "none"
        } else {
            snapshot.topExpenseCategories.take(3).joinToString(" | ") { cat ->
                "${cat.name}: ${CurrencyFormatter.formatRupiah(cat.amount)} (${cat.percentage}%, ${cat.transactionCount}x)"
            }
        }

        val billsText = if (snapshot.upcomingUnpaidBills.isEmpty()) {
            "none"
        } else {
            snapshot.upcomingUnpaidBills.take(2).joinToString(" | ") { bill ->
                "${bill.title}: ${CurrencyFormatter.formatRupiah(bill.amount)} (due in ${bill.daysUntilDue}d)"
            }
        }

        val goalsText = if (snapshot.activeGoals.isEmpty()) {
            "none"
        } else {
            snapshot.activeGoals.take(2).joinToString(" | ") { goal ->
                "${goal.title}: ${CurrencyFormatter.formatRupiah(goal.currentAmount)}/${CurrencyFormatter.formatRupiah(goal.targetAmount)} (${goal.progressPercent}%)"
            }
        }

        val budgetText = if (snapshot.monthlyBudgetLimit > 0L) {
            "${CurrencyFormatter.formatRupiah(snapshot.monthlyBudgetSpent)} / ${CurrencyFormatter.formatRupiah(snapshot.monthlyBudgetLimit)} (remaining: ${CurrencyFormatter.formatRupiah(snapshot.monthlyBudgetRemaining)})"
        } else {
            "not set"
        }

        val dailyBrakeText = if (snapshot.todaySafeLimit > 0L) {
            "${CurrencyFormatter.formatRupiah(snapshot.todaySpent)} / ${CurrencyFormatter.formatRupiah(snapshot.todaySafeLimit)} (${snapshot.todayBrakeLevel.name})"
        } else {
            "${CurrencyFormatter.formatRupiah(snapshot.todaySpent)} (no limit baseline)"
        }

        return """
            User Nickname: ${snapshot.userNickname}
            Period Analyzed: ${snapshot.periodLabel} (${snapshot.todayDateLabel}, ${snapshot.remainingDaysInMonth} days left in month)
            Analysis Lens: ${lens.name} - $lensDirective
            Verified Metrics:
            - Income: ${CurrencyFormatter.formatRupiah(snapshot.totalIncome)}
            - Expenses: ${CurrencyFormatter.formatRupiah(snapshot.totalExpense)}
            - Net Cashflow (Income - Expenses): ${CurrencyFormatter.formatSignedNetRupiah(snapshot.netBalance)}
            - Savings Rate: ${snapshot.savingsRatePercent}%
            - Daily Average Expense: ${CurrencyFormatter.formatRupiah(snapshot.dailyAverageExpense)}
            - Total Wallet Reserve (${snapshot.activeWalletCount} wallets): ${CurrencyFormatter.formatRupiah(snapshot.totalWalletBalance)}
            - Today Spending vs Safe Limit: $dailyBrakeText
            - Monthly Budget: $budgetText
            - 7-Day Expense: ${CurrencyFormatter.formatRupiah(snapshot.rollingSevenDayExpense)} (Prior 7-Day: ${CurrencyFormatter.formatRupiah(snapshot.previousSevenDayExpense)})
            - Top Expense Categories: $categoriesText
            - Upcoming Unpaid Bills: $billsText
            - Active Saving Goals: $goalsText
        """.trimIndent()
    }
}
