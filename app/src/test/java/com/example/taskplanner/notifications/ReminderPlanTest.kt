package com.example.taskplanner.notifications

import com.example.taskplanner.data.local.ReminderOffset
import com.example.taskplanner.data.local.ReminderSettings
import com.example.taskplanner.data.local.TaskEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderPlanTest {
    private val zone = ZoneId.of("UTC")
    private val start = Instant.parse("2028-02-20T00:00:00Z")
    private val task = TaskEntity(
        title = "Tarea",
        dueDate = LocalDate.of(2028, 3, 1),
        id = 14,
        reminders = ReminderSettings(enabled = true, minuteOfDay = 570, offsetsMask = 15)
    )

    @Test
    fun appliesAllFourOffsetsAcrossALeapDay() {
        val times = reminderOccurrences(task, zone)
        assertEquals(
            mapOf(
                ReminderKey(14, ReminderOffset.WEEK) to Instant.parse("2028-02-23T09:30:00Z"),
                ReminderKey(14, ReminderOffset.THREE_DAYS) to Instant.parse("2028-02-27T09:30:00Z"),
                ReminderKey(14, ReminderOffset.ONE_DAY) to Instant.parse("2028-02-29T09:30:00Z"),
                ReminderKey(14, ReminderOffset.DUE_DAY) to Instant.parse("2028-03-01T09:30:00Z")
            ),
            times.mapValues { it.value.at }
        )
    }

    @Test
    fun omitsPastAndEqualTimesAndRetainsOnlyAlreadyQueuedLateAlarms() {
        val times = reminderOccurrences(task, zone)
        val now = Instant.parse("2028-02-27T09:30:00Z")
        val initial = planReminders(emptyMap(), times, true, now)
        assertEquals(setOf(ReminderOffset.ONE_DAY, ReminderOffset.DUE_DAY), initial.schedule.keys.map { it.offset }.toSet())

        val previous = planReminders(emptyMap(), times, true, start).records
        val reconcile = planReminders(previous, times, true, now)
        assertEquals(previous, reconcile.records)
        assertTrue(reconcile.schedule.isEmpty())

        val boot = planReminders(previous, times, true, now, reinstall = true, discardElapsed = true)
        assertEquals(initial.schedule, boot.schedule)
        assertEquals(setOf(ReminderOffset.WEEK, ReminderOffset.THREE_DAYS), boot.cancel.map { it.offset }.toSet())
    }

    @Test
    fun invalidSettingsAndChangesInEligibilityCancelPriorAlarms() {
        val previous = planReminders(emptyMap(), reminderOccurrences(task, zone), true, start).records
        val ineligible = listOf(
            task.copy(dueDate = null),
            task.copy(isCompleted = true),
            task.copy(reminders = task.reminders.copy(enabled = false)),
            task.copy(reminders = task.reminders.copy(offsetsMask = 0))
        )
        for (invalidTask in ineligible) {
            assertTrue(reminderOccurrences(invalidTask, zone).isEmpty())
            assertEquals(previous.keys, planReminders(previous, reminderOccurrences(invalidTask, zone), true, start).cancel)
        }
        // Deleting the task removes all of its candidates from the snapshot.
        assertEquals(previous.keys, planReminders(previous, emptyMap(), true, start).cancel)
    }

    @Test
    fun editingDateTimeAndOffsetsReplacesOnlyTheAffectedStableKeys() {
        val originalTimes = reminderOccurrences(task, zone) + reminderOccurrences(task.copy(id = 15), zone)
        val previous = planReminders(emptyMap(), originalTimes, true, start).records
        val edit = task.copy(
            dueDate = LocalDate.of(2028, 3, 2),
            reminders = ReminderSettings(true, 690, ReminderOffset.DUE_DAY.bit)
        )
        val updated = planReminders(
            previous, reminderOccurrences(edit, zone) + reminderOccurrences(task.copy(id = 15), zone), true, start
        )

        assertEquals(previous.keys.filter { it.taskId == 14L }.toSet(), updated.cancel)
        assertEquals(
            mapOf(ReminderKey(14, ReminderOffset.DUE_DAY) to Instant.parse("2028-03-02T11:30:00Z")),
            updated.schedule
        )
        assertEquals(5, updated.records.size)
    }

    @Test
    fun disablingCancelsPendingAlarmsAndReenablingSchedulesFutureOnly() {
        val configured = reminderOccurrences(task, zone)
        val on = planReminders(emptyMap(), configured, true, start)
        val off = planReminders(on.records, configured, false, start)
        assertEquals(on.schedule.keys, off.cancel)
        assertTrue(off.records.isEmpty())

        val now = Instant.parse("2028-02-29T10:00:00Z")
        val again = planReminders(off.records, configured, true, now)
        assertEquals(setOf(ReminderKey(14, ReminderOffset.DUE_DAY)), again.schedule.keys)
        assertTrue(planReminders(again.records, configured, true, now).schedule.isEmpty())
    }

    @Test
    fun alreadyHandledReminderIsNotScheduledAgainWhenClockGoesBack() {
        val configured = reminderOccurrences(task, zone)
        val handled = configured.mapValues { it.value.copy(handled = true) }
        val off = planReminders(handled, configured, false, start)
        assertEquals(handled, off.records)
        assertTrue(planReminders(off.records, configured, true, start, reinstall = true).schedule.isEmpty())
    }

    @Test
    fun zoneChangeReschedulesPendingButDoesNotReplayHandledOccurrences() {
        val configured = reminderOccurrences(task, zone)
        val dueKey = ReminderKey(task.id, ReminderOffset.DUE_DAY)
        val pending = configured.getValue(dueKey)
        val changed = reminderOccurrences(task, ZoneId.of("America/Los_Angeles"))
        val now = Instant.parse("2028-03-01T10:00:00Z")

        val updated = planReminders(mapOf(dueKey to pending), changed, true, now)
        assertEquals(setOf(dueKey), updated.cancel)
        assertEquals(mapOf(dueKey to Instant.parse("2028-03-01T17:30:00Z")), updated.schedule)

        val handled = pending.copy(handled = true)
        val afterDelivery = planReminders(mapOf(dueKey to handled), changed, true, now)
        assertTrue(afterDelivery.schedule.isEmpty())
        assertEquals(handled, afterDelivery.records[dueKey])
    }

    @Test
    fun localTimeUsesDeviceZoneIncludingDstGapAndOverlap() {
        val sunday = task.copy(
            dueDate = LocalDate.of(2028, 3, 26),
            reminders = ReminderSettings(true, 150)
        )
        val paris = ZoneId.of("Europe/Paris")
        val key = ReminderKey(14, ReminderOffset.DUE_DAY)
        assertEquals(Instant.parse("2028-03-26T01:30:00Z"), reminderOccurrences(sunday, paris)[key]?.at)
        assertEquals(Instant.parse("2028-03-26T02:30:00Z"), reminderOccurrences(sunday, zone)[key]?.at)

        val overlap = sunday.copy(dueDate = LocalDate.of(2028, 10, 29))
        assertEquals(Instant.parse("2028-10-29T00:30:00Z"), reminderOccurrences(overlap, paris)[key]?.at)
    }
}
