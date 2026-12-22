package com.valry.app.core.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.valry.app.core.designsystem.icon.CategoryIconOption
import com.valry.app.core.designsystem.theme.ValryThemeMode
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.domain.model.AnalyticsFocusMode
import com.valry.app.domain.model.AnalyticsPeriod
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.PlanningSection
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.model.Wallet
import com.valry.app.domain.transaction.TransactionPeriodFilter
import com.valry.app.domain.transaction.TransactionSortOrder
import com.valry.app.ui.navigation.ValryTab

enum class ValryLanguage(
    val code: String,
    val nativeLabel: String,
    val localeTag: String,
) {
    INDONESIAN("id", "Bahasa Indonesia", "id-ID"),
    ENGLISH("en", "English", "en-US"),
    ;

    companion object {
        fun fromCode(code: String?): ValryLanguage =
            entries.firstOrNull { it.code == code } ?: INDONESIAN
    }
}

val LocalValryLanguage = staticCompositionLocalOf { ValryLanguage.INDONESIAN }

@Composable
@ReadOnlyComposable
fun tr(id: String, en: String): String =
    if (LocalValryLanguage.current == ValryLanguage.ENGLISH) en else id

fun ValryLanguage.pick(id: String, en: String): String =
    if (this == ValryLanguage.ENGLISH) en else id

fun ValryTab.localizedLabel(lang: ValryLanguage): String = when (this) {
    ValryTab.HOME -> lang.pick("Beranda", "Home")
    ValryTab.TRANSACTIONS -> lang.pick("Transaksi", "Transactions")
    ValryTab.WALLETS -> lang.pick("Dompet", "Wallets")
    ValryTab.PLANNING -> lang.pick("Perencanaan", "Planning")
    ValryTab.SETTINGS -> "Me"
}

fun TransactionType.localizedLabel(lang: ValryLanguage): String = when (this) {
    TransactionType.EXPENSE -> lang.pick("Pengeluaran", "Expense")
    TransactionType.INCOME -> lang.pick("Pemasukan", "Income")
}

fun TransactionType.shortFocusLabel(lang: ValryLanguage): String = when (this) {
    TransactionType.EXPENSE -> lang.pick("Keluar", "Expense")
    TransactionType.INCOME -> lang.pick("Masuk", "Income")
}

fun AnalyticsFocusMode.localizedLabel(lang: ValryLanguage): String = when (this) {
    AnalyticsFocusMode.EXPENSE -> lang.pick("Pengeluaran", "Expenses")
    AnalyticsFocusMode.INCOME -> lang.pick("Pemasukan", "Income")
    AnalyticsFocusMode.TOTAL -> "Total"
}

fun AnalyticsFocusMode.shortFocusLabel(lang: ValryLanguage): String = when (this) {
    AnalyticsFocusMode.EXPENSE -> lang.pick("Keluar", "Expense")
    AnalyticsFocusMode.INCOME -> lang.pick("Masuk", "Income")
    AnalyticsFocusMode.TOTAL -> "Total"
}

fun AnalyticsPeriod.localizedLabel(lang: ValryLanguage): String = when (this) {
    AnalyticsPeriod.TODAY -> lang.pick("Hari Ini", "Today")
    AnalyticsPeriod.SEVEN_DAYS -> lang.pick("7 Hari", "7 Days")
    AnalyticsPeriod.MONTH -> lang.pick("Bulan Ini", "Month")
    AnalyticsPeriod.THREE_MONTHS -> lang.pick("3 Bulan", "3 Months")
}

fun PlanningSection.localizedLabel(lang: ValryLanguage): String = when (this) {
    PlanningSection.BUDGET -> lang.pick("Anggaran", "Budgets")
    PlanningSection.BILLS -> lang.pick("Tagihan", "Bills")
    PlanningSection.GOALS -> lang.pick("Tujuan", "Goals")
}

fun PlanningSection.localizedActionLabel(lang: ValryLanguage): String = when (this) {
    PlanningSection.BUDGET -> lang.pick("Atur Anggaran", "Set Budget")
    PlanningSection.BILLS -> lang.pick("Tambah Tagihan", "Add Bill")
    PlanningSection.GOALS -> lang.pick("Tambah Tujuan", "Add Goal")
}

fun ValryThemeMode.localizedLabel(lang: ValryLanguage): String = when (this) {
    ValryThemeMode.SYSTEM -> lang.pick("Sistem", "System")
    ValryThemeMode.LIGHT -> lang.pick("Terang", "Light")
    ValryThemeMode.DARK -> lang.pick("Gelap", "Dark")
}

fun TransactionSortOrder.localizedLabel(lang: ValryLanguage): String = when (this) {
    TransactionSortOrder.NEWEST -> lang.pick("Terbaru", "Newest")
    TransactionSortOrder.OLDEST -> lang.pick("Terlama", "Oldest")
    TransactionSortOrder.HIGHEST -> lang.pick("Nominal Terbesar", "Highest Amount")
    TransactionSortOrder.LOWEST -> lang.pick("Nominal Terkecil", "Lowest Amount")
}

fun TransactionSortOrder.shortTagOrNull(lang: ValryLanguage): String? = when (this) {
    TransactionSortOrder.NEWEST -> null
    TransactionSortOrder.OLDEST -> lang.pick("Terlama", "Oldest")
    TransactionSortOrder.HIGHEST -> lang.pick("Terbesar", "Highest")
    TransactionSortOrder.LOWEST -> lang.pick("Terkecil", "Lowest")
}

fun TransactionPeriodFilter.localizedLabel(lang: ValryLanguage): String = when (this) {
    TransactionPeriodFilter.All -> lang.pick("Semua", "All")
    TransactionPeriodFilter.CurrentMonth -> lang.pick("Bulan Ini", "This Month")
    is TransactionPeriodFilter.MonthYear -> DateRangeHelper.formatShortMonthYear(yearMonth, lang)
    is TransactionPeriodFilter.Year -> year.toString()
    is TransactionPeriodFilter.SingleDate -> DateRangeHelper.formatShortDate(epochDay, lang)
    is TransactionPeriodFilter.DateRange -> {
        val minDay = minOf(startEpochDay, endEpochDay)
        val maxDay = maxOf(startEpochDay, endEpochDay)
        "${DateRangeHelper.formatShortDate(minDay, lang)} - ${DateRangeHelper.formatShortDate(maxDay, lang)}"
    }
}

private val defaultCategoryEnglishMap = mapOf(
    "Makan & Minum" to "Food & Drink",
    "Kopi & Camilan" to "Coffee & Snacks",
    "Transportasi" to "Transport",
    "Belanja Harian" to "Groceries",
    "Tagihan & Utilitas" to "Bills & Utilities",
    "Hiburan" to "Entertainment",
    "Kesehatan" to "Health",
    "Lainnya" to "Other",
    "Gaji" to "Salary",
    "Proyek & Freelance" to "Freelance & Projects",
    "Investasi" to "Investments",
    "Bonus & Hadiah" to "Bonus & Gifts",
    "Transfer Keluar" to "Transfer Out",
    "Transfer Masuk" to "Transfer In",
)

private val defaultWalletEnglishMap = mapOf(
    "Tunai" to "Cash",
    "Rekening Bank" to "Bank Account",
    "E-Wallet" to "E-Wallet",
)

private val iconEnglishMap = mapOf(
    "restaurant" to "Food",
    "cafe" to "Coffee",
    "car" to "Transport",
    "shopping" to "Shopping",
    "receipt" to "Bills",
    "movie" to "Entertainment",
    "heart" to "Health",
    "home" to "Home",
    "payments" to "Salary",
    "work" to "Work",
    "gift" to "Gifts",
    "trending" to "Investments",
    "flight" to "Travel",
    "school" to "Education",
    "fitness" to "Fitness",
    "pets" to "Pets",
    "bolt" to "Electricity",
    "phone" to "Mobile/Data",
    "fashion" to "Fashion",
    "savings" to "Savings",
    "spa" to "Self-care",
    "gaming" to "Gaming",
    "tools" to "Repairs",
    "other" to "Other",
    "wallet" to "Wallet",
    "bank" to "Bank",
    "card" to "Card",
    "ewallet" to "E-Wallet",
    "flag" to "Goal",
    "transfer_out" to "Transfer Out",
    "transfer_in" to "Transfer In",
    "transfer" to "Transfer",
)

fun CategoryIconOption.localizedLabel(lang: ValryLanguage): String =
    if (lang == ValryLanguage.ENGLISH) iconEnglishMap[key] ?: label else label

fun englishCategoryAliasOrNull(rawName: String): String? = defaultCategoryEnglishMap[rawName]

fun englishWalletAliasOrNull(rawName: String): String? = defaultWalletEnglishMap[rawName]

fun Category.localizedName(lang: ValryLanguage): String =
    if (lang == ValryLanguage.ENGLISH) defaultCategoryEnglishMap[name] ?: name else name

fun Wallet.localizedName(lang: ValryLanguage): String =
    if (lang == ValryLanguage.ENGLISH) defaultWalletEnglishMap[name] ?: name else name
