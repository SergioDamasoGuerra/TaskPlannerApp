package com.example.taskplanner.notifications

import android.content.Context
import android.util.Log
import com.example.taskplanner.data.repository.NotificationPreferences
import com.example.taskplanner.data.repository.TaskRepository
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class ReminderScheduler(
    context: Context,
    private val tasks: TaskRepository,
    private val preferences: NotificationPreferences,
    private val notifications: TaskNotifications
) {
    private val alarms = ReminderAlarms(context)
    private val registry = context.getSharedPreferences("reminder_registry", Context.MODE_PRIVATE)
    private val lock = Mutex()

    fun observeChanges(scope: CoroutineScope) {
        scope.launch {
            var reinstall = true
            combine(tasks.observePending(), preferences.enabled) { _, _ -> Unit }
                .retryWhen { error, _ ->
                    Log.w("ReminderScheduler", "Could not observe reminders", error)
                    delay(5_000)
                    true
                }
                .collect {
                    while (true) {
                        try {
                            reconcile(reinstall = reinstall)
                            reinstall = false
                            break
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            Log.w("ReminderScheduler", "Could not schedule reminders", error)
                            reinstall = true
                            delay(5_000)
                        }
                    }
                }
        }
    }

    suspend fun reconcile(reinstall: Boolean = false, discardElapsed: Boolean = false) = lock.withLock {
        val enabled = preferences.enabled.first()
        val zone = ZoneId.systemDefault()
        val configured = tasks.observePending().first().flatMap { reminderOccurrences(it, zone).entries }
            .associate { it.key to it.value }
        val previous = readRecords()
        val plan = planReminders(previous, configured, enabled, Instant.now(), reinstall, discardElapsed)

        plan.cancel.forEach(alarms::cancel)
        if (plan.records != previous) writeRecords(plan.records)
        plan.schedule.forEach { (key, at) -> alarms.schedule(key, at) }
    }

    suspend fun deliver(key: ReminderKey, scheduledAt: Instant) = lock.withLock {
        val records = readRecords()
        val record = records[key] ?: return@withLock
        if (record.handled || record.at != scheduledAt || scheduledAt > Instant.now()) return@withLock
        if (!preferences.enabled.first()) return@withLock
        val task = tasks.observeById(key.taskId).first() ?: return@withLock
        if (reminderOccurrences(task, ZoneId.systemDefault())[key] != record) return@withLock

        writeRecords(records + (key to record.copy(handled = true)))
        notifications.sendReminder(task, key)
    }

    private fun readRecords(): Map<ReminderKey, ReminderRecord> =
        registry.all.mapNotNull { (tag, value) ->
            val key = reminderKey(tag.substringBefore(':'), tag.substringAfter(':')) ?: return@mapNotNull null
            val record = value as? String ?: return@mapNotNull null
            val parts = record.split('|')
            val timestamp = parts.first().toLongOrNull() ?: return@mapNotNull null
            val localTime = parts.getOrNull(1)?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }
                ?: return@mapNotNull null
            key to ReminderRecord(localTime, Instant.ofEpochMilli(timestamp), parts.getOrNull(2) == "handled")
        }.toMap()

    private fun writeRecords(records: Map<ReminderKey, ReminderRecord>) {
        val editor = registry.edit().clear()
        records.forEach { (key, record) ->
            val status = if (record.handled) "handled" else "pending"
            editor.putString(key.tag, "${record.at.toEpochMilli()}|${record.localTime}|$status")
        }
        check(editor.commit()) { "Could not persist the reminder registry" }
    }
}
