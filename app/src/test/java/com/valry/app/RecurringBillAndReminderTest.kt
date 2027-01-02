package com.valry.app

import com.valry.app.data.local.entity.PlannedBillEntity
import com.valry.app.domain.backup.BackupPlannedBill
import com.valry.app.domain.model.BillRecurrence
import com.valry.app.domain.planning.BillRecurrenceCalculator
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class RecurringBillAndReminderTest {

    private val testJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun nextDueEpochDayHandlesAllRecurrencesAndMonthEndClamp() {
        val jan31 = LocalDate.of(2027, 1, 31).toEpochDay()
        assertNull(BillRecurrenceCalculator.nextDueEpochDay(jan31, BillRecurrence.ONCE))
        assertEquals(
            LocalDate.of(2027, 2, 7).toEpochDay(),
            BillRecurrenceCalculator.nextDueEpochDay(jan31, BillRecurrence.WEEKLY),
        )
        assertEquals(
            LocalDate.of(2027, 2, 28).toEpochDay(),
            BillRecurrenceCalculator.nextDueEpochDay(jan31, BillRecurrence.MONTHLY),
        )
        val leapDay = LocalDate.of(2028, 2, 29).toEpochDay()
        assertEquals(
            LocalDate.of(2029, 2, 28).toEpochDay(),
            BillRecurrenceCalculator.nextDueEpochDay(leapDay, BillRecurrence.YEARLY),
        )
    }

    @Test
    fun computeReminderTriggerMillisSchedulesInDeviceZoneAndCatchesUp() {
        val wib = ZoneId.of("Asia/Jakarta")
        val dueDay = LocalDate.of(2027, 1, 20).toEpochDay()

        // Well before H-3 -> triggers at H-3 09:00 WIB
        val earlyNow = ZonedDateTime.of(2027, 1, 10, 12, 0, 0, 0, wib)
        val earlyTrigger = BillRecurrenceCalculator.computeReminderTriggerMillis(dueDay, 3, earlyNow)
        assertEquals(
            ZonedDateTime.of(2027, 1, 17, 9, 0, 0, 0, wib).toInstant().toEpochMilli(),
            earlyTrigger,
        )

        // After H-3 09:00 but before H-2 09:00 -> catches up to H-2 09:00 WIB
        val midNow = ZonedDateTime.of(2027, 1, 17, 10, 30, 0, 0, wib)
        val midTrigger = BillRecurrenceCalculator.computeReminderTriggerMillis(dueDay, 3, midNow)
        assertEquals(
            ZonedDateTime.of(2027, 1, 18, 9, 0, 0, 0, wib).toInstant().toEpochMilli(),
            midTrigger,
        )

        // Past due date 09:00 -> returns null
        val lateNow = ZonedDateTime.of(2027, 1, 20, 9, 1, 0, 0, wib)
        assertNull(BillRecurrenceCalculator.computeReminderTriggerMillis(dueDay, 3, lateNow))

        // Disabled reminder -> returns null
        assertNull(BillRecurrenceCalculator.computeReminderTriggerMillis(dueDay, -1, earlyNow))
    }

    @Test
    fun selectNextBillReminderGroupsSimultaneousUnpaidBillsAndSkipsPaid() {
        val wita = ZoneId.of("Asia/Makassar")
        val now = ZonedDateTime.of(2027, 1, 10, 8, 0, 0, 0, wita)
        val bills = listOf(
            PlannedBillEntity(1L, "Paid WiFi", 300_000L, 1L, LocalDate.of(2027, 1, 10).toEpochDay(), isPaid = true, recurrence = "MONTHLY", reminderDaysBefore = 1),
            PlannedBillEntity(2L, "Listrik", 400_000L, 1L, LocalDate.of(2027, 1, 11).toEpochDay(), isPaid = false, recurrence = "MONTHLY", reminderDaysBefore = 1),
            PlannedBillEntity(3L, "Air", 150_000L, 1L, LocalDate.of(2027, 1, 13).toEpochDay(), isPaid = false, recurrence = "MONTHLY", reminderDaysBefore = 3),
            PlannedBillEntity(4L, "Later", 200_000L, 1L, LocalDate.of(2027, 1, 25).toEpochDay(), isPaid = false, recurrence = "MONTHLY", reminderDaysBefore = 1),
        )
        val batch = BillRecurrenceCalculator.selectNextBillReminder(bills, now)
        assertNotNull(batch)
        assertEquals(
            ZonedDateTime.of(2027, 1, 10, 9, 0, 0, 0, wita).toInstant().toEpochMilli(),
            batch!!.triggerAtMillis,
        )
        assertEquals(listOf(2L, 3L), batch.bills.map { it.id })

        val dueToday = BillRecurrenceCalculator.findBillsDueForReminderToday(bills, LocalDate.of(2027, 1, 10).toEpochDay())
        assertEquals(listOf(2L, 3L), dueToday.map { it.id })
    }

    @Test
    fun backupPlannedBillSupportsLegacyJsonAndNewRecurrenceFields() {
        val legacyJson = """
            {"id":10,"title":"Kos","amount":1500000,"categoryId":1,"dueEpochDay":20450,"isPaid":false}
        """.trimIndent()
        val parsedLegacy = testJson.decodeFromString(BackupPlannedBill.serializer(), legacyJson)
        assertEquals("ONCE", parsedLegacy.recurrence)
        assertEquals(-1, parsedLegacy.reminderDaysBefore)

        val updated = BackupPlannedBill(
            id = 11L,
            title = "Internet",
            amount = 350_000L,
            categoryId = 2L,
            dueEpochDay = 20_460L,
            isPaid = false,
            recurrence = BillRecurrence.MONTHLY.wireKey,
            reminderDaysBefore = 3,
        )
        val encoded = testJson.encodeToString(BackupPlannedBill.serializer(), updated)
        val decoded = testJson.decodeFromString(BackupPlannedBill.serializer(), encoded)
        assertEquals("MONTHLY", decoded.recurrence)
        assertEquals(3, decoded.reminderDaysBefore)
        assertFalse(decoded.isPaid)
        assertTrue(BillRecurrence.fromWireKey("UNKNOWN") == BillRecurrence.ONCE)
    }
}
