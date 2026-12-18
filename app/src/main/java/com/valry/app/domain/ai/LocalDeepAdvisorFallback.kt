package com.valry.app.domain.ai

import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.ui.home.SpendingBrakeLevel
import kotlin.math.abs
import kotlin.math.roundToLong

object LocalDeepAdvisorFallback {

    fun generate(
        snapshot: FinancialAdvisorSnapshot,
        lens: GeminiAnalysisLens,
    ): String {
        val isEn = snapshot.language == ValryLanguage.ENGLISH
        val name = snapshot.userNickname.ifBlank { if (isEn) "Friend" else "Sahabat Valry" }
        val incomeStr = CurrencyFormatter.formatRupiah(snapshot.totalIncome)
        val expenseStr = CurrencyFormatter.formatRupiah(snapshot.totalExpense)
        val netAbsStr = CurrencyFormatter.formatRupiah(abs(snapshot.netBalance))
        val walletStr = CurrencyFormatter.formatRupiah(snapshot.totalWalletBalance)

        val paragraph1 = when {
            snapshot.totalIncome > 0L && snapshot.netBalance >= 0L -> {
                if (isEn) {
                    val healthDesc = if (snapshot.savingsRatePercent >= 20) {
                        "above the 20% target"
                    } else {
                        "still below the 20% savings benchmark"
                    }
                    "Hi $name, for ${snapshot.periodLabel}, your cashflow shows income of $incomeStr and expenses of $expenseStr, leaving a net surplus of $netAbsStr (${snapshot.savingsRatePercent}% savings rate, $healthDesc)."
                } else {
                    val healthDesc = if (snapshot.savingsRatePercent >= 20) {
                        "melampaui patokan sehat 20%"
                    } else {
                        "masih berada di bawah patokan sehat 20%"
                    }
                    "Halo $name, pada periode ${snapshot.periodLabel}, pemasukan tercatat sebesar $incomeStr dengan pengeluaran $expenseStr, menghasilkan surplus bersih $netAbsStr (rasio tabungan ${snapshot.savingsRatePercent}%, $healthDesc)."
                }
            }
            snapshot.totalIncome > 0L && snapshot.netBalance < 0L -> {
                if (isEn) {
                    "Hi $name, during ${snapshot.periodLabel}, expenses of $expenseStr exceeded income of $incomeStr by $netAbsStr. Your combined wallet reserve of $walletStr is currently bridging that gap."
                } else {
                    "Halo $name, pada periode ${snapshot.periodLabel}, pengeluaran sebesar $expenseStr melampaui pemasukan $incomeStr dengan defisit $netAbsStr. Saldo gabungan dompetmu sebesar $walletStr saat ini menopang selisih tersebut."
                }
            }
            snapshot.totalExpense > 0L -> {
                if (isEn) {
                    "Hi $name, no income is recorded in ${snapshot.periodLabel}, while spending stands at $expenseStr against a wallet reserve of $walletStr."
                } else {
                    "Halo $name, belum ada pemasukan tercatat pada ${snapshot.periodLabel}, sedangkan pengeluaran sudah mencapai $expenseStr dengan total saldo dompet $walletStr."
                }
            }
            else -> {
                if (isEn) {
                    "Hi $name, your ledger has no spending activity yet in ${snapshot.periodLabel}, with $walletStr available across ${snapshot.activeWalletCount} active wallet(s)."
                } else {
                    "Halo $name, belum ada aktivitas transaksi pada ${snapshot.periodLabel}, dengan total saldo $walletStr siap pakai di ${snapshot.activeWalletCount} dompet aktif."
                }
            }
        }

        val topCat = snapshot.topExpenseCategories.firstOrNull()
        val urgentBill = snapshot.upcomingUnpaidBills.firstOrNull()
        val topGoal = snapshot.activeGoals.firstOrNull()

        val paragraph2 = when (lens) {
            GeminiAnalysisLens.CASHFLOW_HEALTH -> {
                val dailyAvgStr = CurrencyFormatter.formatRupiah(snapshot.dailyAverageExpense)
                val brakeLine = when {
                    snapshot.todaySafeLimit > 0L && snapshot.todayBrakeLevel == SpendingBrakeLevel.OVER_LIMIT -> {
                        val safeStr = CurrencyFormatter.formatRupiah(snapshot.todaySafeLimit)
                        val todayStr = CurrencyFormatter.formatRupiah(snapshot.todaySpent)
                        if (isEn) {
                            "Today's spend ($todayStr) passed your $safeStr daily safe pace, so slowing discretionary buys helps protect the remaining ${snapshot.remainingDaysInMonth} day(s) this month."
                        } else {
                            "Pengeluaran hari ini ($todayStr) sudah melewati batas aman $safeStr, sehingga mengerem belanja non-pokok akan menjaga sisa ${snapshot.remainingDaysInMonth} hari bulan ini tetap aman."
                        }
                    }
                    topCat != null -> {
                        val catStr = CurrencyFormatter.formatRupiah(topCat.amount)
                        if (isEn) {
                            "With a daily average spend of $dailyAvgStr, your main cost driver is ${topCat.name} at $catStr (${topCat.percentage}% of total expenses), while total wallet reserves hold at $walletStr."
                        } else {
                            "Dengan rata-rata pengeluaran $dailyAvgStr per hari, porsi biaya terbesar ada di kategori ${topCat.name} sebesar $catStr (${topCat.percentage}% dari total keluar), sementara cadangan dompet tetap berada di $walletStr."
                        }
                    }
                    else -> {
                        if (isEn) {
                            "Your daily spending pace averages $dailyAvgStr across ${snapshot.remainingDaysInMonth} remaining day(s) in the month."
                        } else {
                            "Laju belanja harian rata-rata berada di $dailyAvgStr dengan ${snapshot.remainingDaysInMonth} hari tersisa di bulan ini."
                        }
                    }
                }
                brakeLine
            }

            GeminiAnalysisLens.SPENDING_TRIM -> {
                when {
                    topCat != null && snapshot.topExpenseCategories.size >= 2 -> {
                        val secondCat = snapshot.topExpenseCategories[1]
                        val topStr = CurrencyFormatter.formatRupiah(topCat.amount)
                        val secondStr = CurrencyFormatter.formatRupiah(secondCat.amount)
                        if (isEn) {
                            "Spending is concentrated in ${topCat.name} ($topStr, ${topCat.percentage}%) and ${secondCat.name} ($secondStr, ${secondCat.percentage}%). Trimming recurring impulses in ${topCat.name} gives the fastest cash relief."
                        } else {
                            "Pengeluaranmu terkonsentrasi di ${topCat.name} ($topStr, ${topCat.percentage}%) dan ${secondCat.name} ($secondStr, ${secondCat.percentage}%). Menahan belanja berulang di pos ${topCat.name} memberi ruang hemat paling cepat."
                        }
                    }
                    topCat != null -> {
                        val topStr = CurrencyFormatter.formatRupiah(topCat.amount)
                        if (isEn) {
                            "${topCat.name} accounts for $topStr (${topCat.percentage}% of total expenses). Reviewing small frequent transactions here will directly lift your net margin."
                        } else {
                            "Kategori ${topCat.name} menyerap $topStr (${topCat.percentage}% dari seluruh pengeluaran). Meninjau transaksi kecil berulang di pos ini akan langsung menaikkan sisa bersihmu."
                        }
                    }
                    else -> {
                        if (isEn) {
                            "No dominant spending category has built up yet, making it easy to enforce a clear weekly cap before habits lock in."
                        } else {
                            "Belum ada kategori pengeluaran yang menonjol tinggi, sehingga ini waktu ideal untuk menetapkan batas mingguan sebelum pola belanja membengkak."
                        }
                    }
                }
            }

            GeminiAnalysisLens.SAVINGS_GOALS -> {
                when {
                    urgentBill != null && topGoal != null -> {
                        val billStr = CurrencyFormatter.formatRupiah(urgentBill.amount)
                        val goalRemain = CurrencyFormatter.formatRupiah((topGoal.targetAmount - topGoal.currentAmount).coerceAtLeast(0L))
                        if (isEn) {
                            "Before boosting ${topGoal.title} ($goalRemain left to target, ${topGoal.progressPercent}% funded), reserve $billStr for upcoming ${urgentBill.title} due in ${urgentBill.daysUntilDue} day(s)."
                        } else {
                            "Sebelum menambah setoran ke tujuan ${topGoal.title} (kurang $goalRemain lagi, progres ${topGoal.progressPercent}%), pastikan dana $billStr dicadangkan lebih dulu untuk tagihan ${urgentBill.title} (${urgentBill.daysUntilDue} hari lagi)."
                        }
                    }
                    topGoal != null -> {
                        val currentStr = CurrencyFormatter.formatRupiah(topGoal.currentAmount)
                        val targetStr = CurrencyFormatter.formatRupiah(topGoal.targetAmount)
                        if (isEn) {
                            "Your active goal ${topGoal.title} stands at $currentStr of $targetStr (${topGoal.progressPercent}%). Locking in transfers right after income arrives avoids accidental spending drift."
                        } else {
                            "Tujuan aktifmu ${topGoal.title} kini terisi $currentStr dari target $targetStr (${topGoal.progressPercent}%). Mengamankan setoran di awal periode membantu dana tidak terpakai untuk kebutuhan harian."
                        }
                    }
                    urgentBill != null -> {
                        val billStr = CurrencyFormatter.formatRupiah(urgentBill.amount)
                        if (isEn) {
                            "Upcoming bill ${urgentBill.title} requires $billStr within ${urgentBill.daysUntilDue} day(s). Reserving fixed commitments early reveals how much true surplus is free to save."
                        } else {
                            "Ada tagihan ${urgentBill.title} sebesar $billStr dalam ${urgentBill.daysUntilDue} hari ke depan. Memisahkan pos wajib lebih awal membuat sisa surplus untuk ditabung terlihat jauh lebih akurat."
                        }
                    }
                    else -> {
                        if (isEn) {
                            "With $walletStr across your wallets and no active goal target yet, naming one clear savings target in Planning will turn loose cash into structured progress."
                        } else {
                            "Dengan total saldo $walletStr dan belum adanya target tabungan aktif, membuat satu tujuan di Tab Perencanaan akan menjaga sisa kas tetap terarah."
                        }
                    }
                }
            }
        }

        val paragraph3 = buildConcreteAction(snapshot = snapshot, topCat = topCat, urgentBill = urgentBill, topGoal = topGoal, isEn = isEn)

        return FinancialPromptBuilder.sanitizeAiText("$paragraph1\n\n$paragraph2\n\n$paragraph3")
    }

    private fun buildConcreteAction(
        snapshot: FinancialAdvisorSnapshot,
        topCat: CategoryFact?,
        urgentBill: BillFact?,
        topGoal: GoalFact?,
        isEn: Boolean,
    ): String {
        val suggestedSave = when {
            snapshot.netBalance >= 100_000L -> ((snapshot.netBalance * 0.4).roundToLong() / 10_000L).coerceAtLeast(1L) * 10_000L
            snapshot.netBalance > 0L -> snapshot.netBalance
            topCat != null && topCat.amount >= 50_000L -> ((topCat.amount * 0.15).roundToLong() / 5_000L).coerceAtLeast(1L) * 5_000L
            else -> 50_000L
        }
        val actionAmtStr = CurrencyFormatter.formatRupiah(suggestedSave)

        return when {
            urgentBill != null && urgentBill.daysUntilDue <= 5L -> {
                val billStr = CurrencyFormatter.formatRupiah(urgentBill.amount)
                if (isEn) {
                    "Concrete step this week: Ring-fence $billStr today for ${urgentBill.title}, and pause non-essential purchases if ${topCat?.name ?: "discretionary spend"} approaches your daily safe limit."
                } else {
                    "Langkah konkret minggu ini: Pisahkan dana $billStr hari ini khusus untuk tagihan ${urgentBill.title}, lalu tunda belanja non-pokok di pos ${topCat?.name ?: "harian"} agar batas aman tidak terlewati."
                }
            }
            snapshot.netBalance > 0L && topGoal != null -> {
                if (isEn) {
                    "Concrete step this week: Move $actionAmtStr into ${topGoal.title} in Planning right now so that portion of your surplus stays protected before weekly expenses build up."
                } else {
                    "Langkah konkret minggu ini: Alokasikan $actionAmtStr sekarang ke tujuan ${topGoal.title} di Tab Perencanaan agar sebagian surplusmu langsung aman sebelum terpakai belanja mingguan."
                }
            }
            snapshot.netBalance > 0L -> {
                if (isEn) {
                    "Concrete step this week: Transfer $actionAmtStr into a dedicated savings wallet or emergency reserve before making any new discretionary purchases this weekend."
                } else {
                    "Langkah konkret minggu ini: Sisihkan $actionAmtStr ke dompet tabungan atau dana darurat terpisah sekarang juga sebelum akhir pekan tiba agar rasio tabunganmu tetap terjaga."
                }
            }
            topCat != null -> {
                if (isEn) {
                    "Concrete step this week: Cut $actionAmtStr from ${topCat.name} over the next 7 days by skipping non-essential orders so your monthly net cashflow returns toward balance."
                } else {
                    "Langkah konkret minggu ini: Pangkas pengeluaran di kategori ${topCat.name} minimal $actionAmtStr selama 7 hari ke depan dengan menunda transaksi sekunder agar arus kas kembali sehat."
                }
            }
            else -> {
                if (isEn) {
                    "Concrete step this week: Log every daily expense in Home so Valry can map your baseline pace and protect your monthly cashflow target."
                } else {
                    "Langkah konkret minggu ini: Catat setiap pengeluaran kecil harian di Beranda selama 7 hari ke depan agar batas aman harian dan rasio tabungan bisa dipantau akurat."
                }
            }
        }
    }
}
