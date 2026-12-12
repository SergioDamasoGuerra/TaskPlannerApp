package com.example.taskplanner.notifications

import com.example.taskplanner.data.local.ReminderOffset
import com.example.taskplanner.data.local.TaskEntity
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

internal data class ReminderKey(val taskId: Long, val offset: ReminderOffset) {
    val tag: String get() = "$taskId:${offset.days}"
}

internal data class ReminderRecord(
    val localTime: LocalDateTime,
    val at: Instant,
    val handled: Boolean = false
)

internal data class ReminderPlan(
    val records: Map<ReminderKey, ReminderRecord>,
    val cancel: Set<ReminderKey>,
    val schedule: Map<ReminderKey, Instant>
)

internal fun reminderOccurrences(task: TaskEntity, zone: ZoneId): Map<ReminderKey, ReminderRecord> {
    val dueDate = task.dueDate ?: return emptyMap()
    if (task.isCompleted || !task.reminders.enabled) return emptyMap()

    return ReminderOffset.entries.filter(task.reminders::includes).associate { offset ->
        val localTime = dueDate.minusDays(offset.days).atTime(task.reminders.time)
        ReminderKey(task.id, offset) to ReminderRecord(localTime, localTime.atZone(zone).toInstant())
    }
}

internal fun planReminders(
    previous: Map<ReminderKey, ReminderRecord>,
    configured: Map<ReminderKey, ReminderRecord>,
    enabled: Boolean,
    now: Instant,
    reinstall: Boolean = false,
    discardElapsed: Boolean = false
): ReminderPlan {
    val records = buildMap {
        for ((key, occurrence) in configured) {
            val existing = previous[key]
            when {
                // A timezone change moves pending alarms but should never replay a delivered local occurrence.
                existing?.handled == true && existing.localTime == occurrence.localTime -> put(key, existing)
                enabled && occurrence.at > now -> put(key, occurrence)
                // An inexact alarm can already be due while Android still has it queued.
                enabled && !discardElapsed && existing == occurrence -> put(key, existing)
            }
        }
    }
    val cancel = previous.filter { (key, old) -> !old.handled && records[key] != old }.keys
    val schedule = records.filter { (key, record) ->
        !record.handled && record.at > now && (reinstall || previous[key] != record)
    }.mapValues { it.value.at }
    return ReminderPlan(records, cancel, schedule)
}
