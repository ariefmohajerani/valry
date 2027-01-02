package com.valry.app.domain.planning

import com.valry.app.data.local.entity.PlannedBillEntity
import com.valry.app.domain.model.BillRecurrence
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

data class ScheduledBillReminderBatch(
    val triggerAtMillis: Long,
    val bills: List<PlannedBillEntity>,
)

object BillRecurrenceCalculator {
    const val DEFAULT_REMINDER_HOUR = 9
    const val DEFAULT_REMINDER_MINUTE = 0

    fun nextDueEpochDay(
        currentDueEpochDay: Long,
        recurrence: BillRecurrence,
    ): Long? {
        val currentDate = LocalDate.ofEpochDay(currentDueEpochDay)
        return when (recurrence) {
            BillRecurrence.ONCE -> null
            BillRecurrence.WEEKLY -> currentDate.plusWeeks(1).toEpochDay()
            BillRecurrence.MONTHLY -> currentDate.plusMonths(1).toEpochDay()
            BillRecurrence.YEARLY -> currentDate.plusYears(1).toEpochDay()
        }
    }

    fun computeReminderTriggerMillis(
        dueEpochDay: Long,
        reminderDaysBefore: Int,
        now: ZonedDateTime = ZonedDateTime.now(ZoneId.systemDefault()),
        reminderHour: Int = DEFAULT_REMINDER_HOUR,
        reminderMinute: Int = DEFAULT_REMINDER_MINUTE,
    ): Long? {
        if (reminderDaysBefore < 0) return null
        val dueDate = LocalDate.ofEpochDay(dueEpochDay)
        val reminderStart = dueDate.minusDays(reminderDaysBefore.toLong())
        val startDate = if (reminderStart.isBefore(now.toLocalDate())) now.toLocalDate() else reminderStart

        var candidate = startDate
        while (!candidate.isAfter(dueDate)) {
            val target = candidate.atTime(reminderHour, reminderMinute).atZone(now.zone)
            if (target.isAfter(now)) {
                return target.toInstant().toEpochMilli()
            }
            candidate = candidate.plusDays(1)
        }
        return null
    }

    fun selectNextBillReminder(
        bills: List<PlannedBillEntity>,
        now: ZonedDateTime = ZonedDateTime.now(ZoneId.systemDefault()),
        reminderHour: Int = DEFAULT_REMINDER_HOUR,
        reminderMinute: Int = DEFAULT_REMINDER_MINUTE,
    ): ScheduledBillReminderBatch? {
        var earliestMillis: Long? = null
        val matched = mutableListOf<PlannedBillEntity>()
        for (bill in bills) {
            if (bill.isPaid || bill.reminderDaysBefore < 0) continue
            val trigger = computeReminderTriggerMillis(
                dueEpochDay = bill.dueEpochDay,
                reminderDaysBefore = bill.reminderDaysBefore,
                now = now,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute,
            ) ?: continue
            val currentEarliest = earliestMillis
            when {
                currentEarliest == null || trigger < currentEarliest -> {
                    earliestMillis = trigger
                    matched.clear()
                    matched.add(bill)
                }
                trigger == currentEarliest -> matched.add(bill)
            }
        }
        val finalMillis = earliestMillis ?: return null
        return ScheduledBillReminderBatch(triggerAtMillis = finalMillis, bills = matched)
    }

    fun findBillsDueForReminderToday(
        bills: List<PlannedBillEntity>,
        todayEpochDay: Long,
    ): List<PlannedBillEntity> = bills.filter { bill ->
        !bill.isPaid &&
            bill.reminderDaysBefore >= 0 &&
            todayEpochDay in (bill.dueEpochDay - bill.reminderDaysBefore.toLong())..bill.dueEpochDay
    }
}
