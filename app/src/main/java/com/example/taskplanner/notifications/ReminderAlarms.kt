package com.example.taskplanner.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.taskplanner.data.local.ReminderOffset
import java.time.Instant

internal const val reminderAlarmAction = "com.example.taskplanner.DELIVER_REMINDER"
internal const val alarmTimeExtra = "reminderTime"

internal class ReminderAlarms(private val context: Context) {
    private val manager = context.getSystemService(AlarmManager::class.java)

    fun schedule(key: ReminderKey, at: Instant) {
        val intent = alarmIntent(key).putExtra(alarmTimeExtra, at.toEpochMilli())
        val pending = PendingIntent.getBroadcast(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toEpochMilli(), pending)
    }

    fun cancel(key: ReminderKey) {
        val pending = PendingIntent.getBroadcast(
            context, 0, alarmIntent(key), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        manager.cancel(pending)
        pending.cancel()
    }

    private fun alarmIntent(key: ReminderKey) = Intent(context, ReminderReceiver::class.java)
        .setAction(reminderAlarmAction)
        .setData(Uri.Builder().scheme("taskplanner").authority("reminder")
            .appendPath(key.taskId.toString()).appendPath(key.offset.days.toString()).build())
}

internal fun reminderKey(taskId: String?, days: String?): ReminderKey? {
    val id = taskId?.toLongOrNull()?.takeIf { it > 0 } ?: return null
    val offset = ReminderOffset.entries.firstOrNull { it.days.toString() == days } ?: return null
    return ReminderKey(id, offset)
}
