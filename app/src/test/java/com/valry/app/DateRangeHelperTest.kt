package com.valry.app

import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.util.DateRangeHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class DateRangeHelperTest {

    @Test
    fun monthBounds_coversExactStartAndEndDaysOfMonth() {
        val febLeap = YearMonth.of(2024, 2)
        val bounds = DateRangeHelper.monthBounds(febLeap)
        assertEquals(LocalDate.of(2024, 2, 1).toEpochDay(), bounds.start)
        assertEquals(LocalDate.of(2024, 2, 29).toEpochDay(), bounds.endInclusive)
    }

    @Test
    fun lastDaysBounds_coversExactSevenDayWindow() {
        val today = LocalDate.of(2026, 12, 16)
        val bounds = DateRangeHelper.lastDaysBounds(7L, today)
        assertEquals(LocalDate.of(2026, 12, 10).toEpochDay(), bounds.start)
        assertEquals(LocalDate.of(2026, 12, 16).toEpochDay(), bounds.endInclusive)
        assertEquals(7L, bounds.endInclusive - bounds.start + 1L)
    }

    @Test
    fun lastThreeMonthsBounds_spansThreeCalendarMonths() {
        val anchor = YearMonth.of(2026, 12)
        val bounds = DateRangeHelper.lastThreeMonthsBounds(anchor)
        assertEquals(LocalDate.of(2026, 10, 1).toEpochDay(), bounds.start)
        assertEquals(LocalDate.of(2026, 12, 31).toEpochDay(), bounds.endInclusive)
    }

    @Test
    fun formatRelativeDayHeader_returnsIndonesianLabels() {
        val today = LocalDate.of(2026, 12, 16)
        assertEquals("Hari Ini", DateRangeHelper.formatRelativeDayHeader(today.toEpochDay(), today))
        assertEquals(
            "Kemarin",
            DateRangeHelper.formatRelativeDayHeader(today.minusDays(1).toEpochDay(), today),
        )
        val older = DateRangeHelper.formatRelativeDayHeader(today.minusDays(3).toEpochDay(), today)
        assertTrue(older.contains("2026"))
        assertTrue(older.contains("13"))
    }

    @Test
    fun formatRelativeDayHeader_returnsEnglishLabels() {
        val today = LocalDate.of(2026, 12, 16)
        assertEquals(
            "Today",
            DateRangeHelper.formatRelativeDayHeader(today.toEpochDay(), today, ValryLanguage.ENGLISH),
        )
        assertEquals(
            "Yesterday",
            DateRangeHelper.formatRelativeDayHeader(
                today.minusDays(1).toEpochDay(),
                today,
                ValryLanguage.ENGLISH,
            ),
        )
        val older = DateRangeHelper.formatRelativeDayHeader(
            today.minusDays(3).toEpochDay(),
            today,
            ValryLanguage.ENGLISH,
        )
        assertTrue(older.contains("2026"))
        assertTrue(older.contains("13"))
    }

    @Test
    fun formatLocalTimeAndDraftTimestamp_respectZoneAndRelativeDay() {
        val jakarta = java.time.ZoneId.of("Asia/Jakarta")
        val today = LocalDate.of(2026, 12, 21)
        val sameDayMillis = today.atTime(14, 25).atZone(jakarta).toInstant().toEpochMilli()
        val yesterdayMillis = today.minusDays(1).atTime(9, 5).atZone(jakarta).toInstant().toEpochMilli()
        val olderMillis = today.minusDays(5).atTime(21, 40).atZone(jakarta).toInstant().toEpochMilli()

        assertEquals("14:25", DateRangeHelper.formatLocalTime(sameDayMillis, jakarta))
        assertEquals(
            "14:25",
            DateRangeHelper.formatDraftTimestamp(sameDayMillis, today, jakarta, ValryLanguage.INDONESIAN),
        )
        assertEquals(
            "Kemarin, 09:05",
            DateRangeHelper.formatDraftTimestamp(yesterdayMillis, today, jakarta, ValryLanguage.INDONESIAN),
        )
        assertEquals(
            "Yesterday, 09:05",
            DateRangeHelper.formatDraftTimestamp(yesterdayMillis, today, jakarta, ValryLanguage.ENGLISH),
        )
        val olderId = DateRangeHelper.formatDraftTimestamp(olderMillis, today, jakarta, ValryLanguage.INDONESIAN)
        val olderEn = DateRangeHelper.formatDraftTimestamp(olderMillis, today, jakarta, ValryLanguage.ENGLISH)
        assertTrue(olderId.contains("16") && olderId.endsWith("21:40"))
        assertTrue(olderEn.contains("16") && olderEn.endsWith("21:40"))
    }
}
