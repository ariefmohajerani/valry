package com.valry.app.core.util

import com.valry.app.core.i18n.ValryLanguage
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateRangeHelper {
    private val indonesianLocale = Locale.forLanguageTag("id-ID")
    private val englishLocale = Locale.forLanguageTag("en-US")

    private val idMonthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", indonesianLocale)
    private val idShortMonthYearFormatter = DateTimeFormatter.ofPattern("MMM yyyy", indonesianLocale)
    private val idShortDateFormatter = DateTimeFormatter.ofPattern("d MMM", indonesianLocale)
    private val idFullDayDateFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", indonesianLocale)
    private val idFullMonthDayFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", indonesianLocale)

    private val enMonthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", englishLocale)
    private val enShortMonthYearFormatter = DateTimeFormatter.ofPattern("MMM yyyy", englishLocale)
    private val enShortDateFormatter = DateTimeFormatter.ofPattern("MMM d", englishLocale)
    private val enFullDayDateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", englishLocale)
    private val enFullMonthDayFormatter = DateTimeFormatter.ofPattern("MMMM d, yyyy", englishLocale)

    private fun localeFor(language: ValryLanguage): Locale =
        if (language == ValryLanguage.ENGLISH) englishLocale else indonesianLocale

    fun formatMonthYear(
        yearMonth: YearMonth,
        language: ValryLanguage = ValryLanguage.INDONESIAN,
    ): String {
        val formatter = if (language == ValryLanguage.ENGLISH) enMonthYearFormatter else idMonthYearFormatter
        val raw = yearMonth.format(formatter)
        val locale = localeFor(language)
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    }

    fun formatShortMonthYear(
        yearMonth: YearMonth,
        language: ValryLanguage = ValryLanguage.INDONESIAN,
    ): String {
        val formatter = if (language == ValryLanguage.ENGLISH) enShortMonthYearFormatter else idShortMonthYearFormatter
        val raw = yearMonth.format(formatter)
        val locale = localeFor(language)
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    }

    fun formatShortDate(
        epochDay: Long,
        language: ValryLanguage = ValryLanguage.INDONESIAN,
    ): String {
        val formatter = if (language == ValryLanguage.ENGLISH) enShortDateFormatter else idShortDateFormatter
        return LocalDate.ofEpochDay(epochDay).format(formatter)
    }

    fun formatFullDate(
        epochDay: Long,
        language: ValryLanguage = ValryLanguage.INDONESIAN,
    ): String {
        val formatter = if (language == ValryLanguage.ENGLISH) enFullMonthDayFormatter else idFullMonthDayFormatter
        return LocalDate.ofEpochDay(epochDay).format(formatter)
    }

    fun formatRelativeDayHeader(
        epochDay: Long,
        today: LocalDate = LocalDate.now(),
        language: ValryLanguage = ValryLanguage.INDONESIAN,
    ): String {
        val date = LocalDate.ofEpochDay(epochDay)
        return when (date) {
            today -> if (language == ValryLanguage.ENGLISH) "Today" else "Hari Ini"
            today.minusDays(1) -> if (language == ValryLanguage.ENGLISH) "Yesterday" else "Kemarin"
            else -> {
                val formatter = if (language == ValryLanguage.ENGLISH) enFullDayDateFormatter else idFullDayDateFormatter
                val raw = date.format(formatter)
                val locale = localeFor(language)
                raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
            }
        }
    }

    fun formatDateChipLabel(
        epochDay: Long,
        today: LocalDate = LocalDate.now(),
        language: ValryLanguage = ValryLanguage.INDONESIAN,
    ): String {
        val date = LocalDate.ofEpochDay(epochDay)
        return when (date) {
            today -> if (language == ValryLanguage.ENGLISH) "Today" else "Hari Ini"
            today.minusDays(1) -> if (language == ValryLanguage.ENGLISH) "Yesterday" else "Kemarin"
            else -> formatShortDate(epochDay, language)
        }
    }

    fun monthBounds(yearMonth: YearMonth): ClosedRange<Long> {
        val start = yearMonth.atDay(1).toEpochDay()
        val end = yearMonth.atEndOfMonth().toEpochDay()
        return start..end
    }

    fun yearBounds(year: Int): ClosedRange<Long> {
        val start = LocalDate.of(year, 1, 1).toEpochDay()
        val end = LocalDate.of(year, 12, 31).toEpochDay()
        return start..end
    }

    fun formatFullDayAndDate(
        date: LocalDate = LocalDate.now(),
        language: ValryLanguage = ValryLanguage.INDONESIAN,
    ): String {
        val formatter = if (language == ValryLanguage.ENGLISH) {
            enFullDayDateFormatter
        } else {
            idFullDayDateFormatter
        }
        return date.format(formatter)
    }

    fun todayBounds(today: LocalDate = LocalDate.now()): ClosedRange<Long> {
        val epoch = today.toEpochDay()
        return epoch..epoch
    }

    fun lastDaysBounds(
        days: Long,
        today: LocalDate = LocalDate.now(),
    ): ClosedRange<Long> {
        val safeDays = days.coerceAtLeast(1L)
        val start = today.minusDays(safeDays - 1L).toEpochDay()
        val end = today.toEpochDay()
        return start..end
    }

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    fun formatLocalTime(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String = Instant.ofEpochMilli(epochMillis)
        .atZone(zoneId)
        .toLocalTime()
        .format(timeFormatter)

    fun formatDraftTimestamp(
        detectedAtMillis: Long,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        language: ValryLanguage = ValryLanguage.INDONESIAN,
    ): String {
        val zoned = Instant.ofEpochMilli(detectedAtMillis).atZone(zoneId)
        val time = zoned.toLocalTime().format(timeFormatter)
        val date = zoned.toLocalDate()
        return when (date) {
            today -> time
            today.minusDays(1) -> {
                val yesterday = if (language == ValryLanguage.ENGLISH) "Yesterday" else "Kemarin"
                "$yesterday, $time"
            }
            else -> "${formatShortDate(date.toEpochDay(), language)}, $time"
        }
    }

    fun lastThreeMonthsBounds(anchorMonth: YearMonth): ClosedRange<Long> {
        val start = anchorMonth.minusMonths(2).atDay(1).toEpochDay()
        val end = anchorMonth.atEndOfMonth().toEpochDay()
        return start..end
    }
}
