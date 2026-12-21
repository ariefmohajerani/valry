package com.valry.app

import com.valry.app.core.reminder.DailyReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class DailyReminderSchedulerTest {

    @Test
    fun schedulesSameDayWhenTargetTimeIsAheadInWib() {
        val wib = ZoneId.of("Asia/Jakarta")
        val now = ZonedDateTime.of(2026, 12, 20, 11, 0, 0, 0, wib)

        val triggerMillis = DailyReminderScheduler.computeNextReminderTriggerMillis(
            hour = 11,
            minute = 13,
            now = now,
        )
        val trigger = Instant.ofEpochMilli(triggerMillis).atZone(wib)
        assertEquals(2026, trigger.year)
        assertEquals(12, trigger.monthValue)
        assertEquals(20, trigger.dayOfMonth)
        assertEquals(11, trigger.hour)
        assertEquals(13, trigger.minute)
        assertEquals(0, trigger.second)
        assertEquals(13L * 60L * 1000L, triggerMillis - now.toInstant().toEpochMilli())
    }

    @Test
    fun schedulesNextDayWhenTargetTimeHasPassedOrMatchesNow() {
        val wib = ZoneId.of("Asia/Jakarta")
        val exactNow = ZonedDateTime.of(2026, 12, 20, 11, 13, 0, 0, wib)
        val laterNow = ZonedDateTime.of(2026, 12, 20, 11, 15, 0, 0, wib)

        val fromExact = Instant.ofEpochMilli(
            DailyReminderScheduler.computeNextReminderTriggerMillis(11, 13, exactNow),
        ).atZone(wib)
        val fromLater = Instant.ofEpochMilli(
            DailyReminderScheduler.computeNextReminderTriggerMillis(11, 13, laterNow),
        ).atZone(wib)

        assertEquals(21, fromExact.dayOfMonth)
        assertEquals(11, fromExact.hour)
        assertEquals(13, fromExact.minute)
        assertEquals(21, fromLater.dayOfMonth)
        assertEquals(11, fromLater.hour)
        assertEquals(13, fromLater.minute)
    }

    @Test
    fun respectsDeviceTimeZoneForIndonesianOffsets() {
        val wib = ZoneId.of("Asia/Jakarta")
        val wita = ZoneId.of("Asia/Makassar")
        val wit = ZoneId.of("Asia/Jayapura")

        val nowWib = ZonedDateTime.of(2026, 12, 20, 8, 0, 0, 0, wib)
        val nowWita = ZonedDateTime.of(2026, 12, 20, 8, 0, 0, 0, wita)
        val nowWit = ZonedDateTime.of(2026, 12, 20, 8, 0, 0, 0, wit)

        val triggerWib = DailyReminderScheduler.computeNextReminderTriggerMillis(11, 13, nowWib)
        val triggerWita = DailyReminderScheduler.computeNextReminderTriggerMillis(11, 13, nowWita)
        val triggerWit = DailyReminderScheduler.computeNextReminderTriggerMillis(11, 13, nowWit)

        val oneHourMs = 60L * 60L * 1000L
        assertEquals(oneHourMs, triggerWib - triggerWita)
        assertEquals(oneHourMs, triggerWita - triggerWit)
    }

    @Test
    fun wrapsAcrossMidnightCorrectly() {
        val wib = ZoneId.of("Asia/Jakarta")
        val lateNight = ZonedDateTime.of(2026, 12, 20, 23, 55, 0, 0, wib)
        val trigger = Instant.ofEpochMilli(
            DailyReminderScheduler.computeNextReminderTriggerMillis(0, 5, lateNight),
        ).atZone(wib)

        assertEquals(21, trigger.dayOfMonth)
        assertEquals(0, trigger.hour)
        assertEquals(5, trigger.minute)
        assertEquals(10L * 60L * 1000L, trigger.toInstant().toEpochMilli() - lateNight.toInstant().toEpochMilli())
    }

    @Test
    fun clampsOutOfRangeHourAndMinute() {
        val wib = ZoneId.of("Asia/Jakarta")
        val morning = ZonedDateTime.of(2026, 12, 20, 8, 0, 0, 0, wib)

        val high = Instant.ofEpochMilli(
            DailyReminderScheduler.computeNextReminderTriggerMillis(25, 70, morning),
        ).atZone(wib)
        assertEquals(23, high.hour)
        assertEquals(59, high.minute)

        val low = Instant.ofEpochMilli(
            DailyReminderScheduler.computeNextReminderTriggerMillis(-1, -5, morning),
        ).atZone(wib)
        assertEquals(21, low.dayOfMonth)
        assertEquals(0, low.hour)
        assertEquals(0, low.minute)
    }

    @Test
    fun formatsDeviceTimeZoneLabelsClearly() {
        val wib = ZoneId.of("Asia/Jakarta")
        val wita = ZoneId.of("Asia/Makassar")
        val wit = ZoneId.of("Asia/Jayapura")
        val utc = ZoneId.of("UTC")

        assertEquals(
            "WIB (UTC+7)",
            DailyReminderScheduler.formatDeviceTimeZoneLabel(wib, ZonedDateTime.of(2026, 12, 20, 11, 0, 0, 0, wib)),
        )
        assertEquals(
            "WITA (UTC+8)",
            DailyReminderScheduler.formatDeviceTimeZoneLabel(wita, ZonedDateTime.of(2026, 12, 20, 11, 0, 0, 0, wita)),
        )
        assertEquals(
            "WIT (UTC+9)",
            DailyReminderScheduler.formatDeviceTimeZoneLabel(wit, ZonedDateTime.of(2026, 12, 20, 11, 0, 0, 0, wit)),
        )
        assertEquals(
            "UTC (UTC)",
            DailyReminderScheduler.formatDeviceTimeZoneLabel(utc, ZonedDateTime.of(2026, 12, 20, 11, 0, 0, 0, utc)),
        )
    }
}
