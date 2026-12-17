package com.valry.app.core.util

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateRangeHelper {
    private val indonesianLocale = Locale.forLanguageTag("id-ID")
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", indonesianLocale)
    private val shortMonthYearFormatter = DateTimeFormatter.ofPattern("MMM yyyy", indonesianLocale)
    private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM", indonesianLocale)
    private val fullDayDateFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", indonesianLocale)
    private val fullMonthDayFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", indonesianLocale)

    fun formatMonthYear(yearMonth: YearMonth): String {
        val raw = yearMonth.format(monthYearFormatter)
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(indonesianLocale) else it.toString() }
    }

    fun formatShortMonthYear(yearMonth: YearMonth): String {
        val raw = yearMonth.format(shortMonthYearFormatter)
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(indonesianLocale) else it.toString() }
    }

    fun formatShortDate(epochDay: Long): String {
        return LocalDate.ofEpochDay(epochDay).format(shortDateFormatter)
    }

    fun formatFullDate(epochDay: Long): String {
        return LocalDate.ofEpochDay(epochDay).format(fullMonthDayFormatter)
    }

    fun formatRelativeDayHeader(
        epochDay: Long,
        today: LocalDate = LocalDate.now(),
    ): String {
        val date = LocalDate.ofEpochDay(epochDay)
        return when (date) {
            today -> "Hari Ini"
            today.minusDays(1) -> "Kemarin"
            else -> {
                val raw = date.format(fullDayDateFormatter)
                raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(indonesianLocale) else it.toString() }
            }
        }
    }

    fun formatDateChipLabel(
        epochDay: Long,
        today: LocalDate = LocalDate.now(),
    ): String {
        val date = LocalDate.ofEpochDay(epochDay)
        return when (date) {
            today -> "Hari Ini"
            today.minusDays(1) -> "Kemarin"
            else -> date.format(shortDateFormatter)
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

    fun lastDaysBounds(
        days: Long,
        today: LocalDate = LocalDate.now(),
    ): ClosedRange<Long> {
        val safeDays = days.coerceAtLeast(1L)
        val start = today.minusDays(safeDays - 1L).toEpochDay()
        val end = today.toEpochDay()
        return start..end
    }

    fun lastThreeMonthsBounds(anchorMonth: YearMonth): ClosedRange<Long> {
        val start = anchorMonth.minusMonths(2).atDay(1).toEpochDay()
        val end = anchorMonth.atEndOfMonth().toEpochDay()
        return start..end
    }
}
