package com.example.taskplanner.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.taskplanner.MainActivity
import com.example.taskplanner.R
import com.example.taskplanner.data.local.TaskEntity
import com.example.taskplanner.ui.tasks.formatTaskDate

internal const val openReminderTaskAction = "com.example.taskplanner.OPEN_REMINDER_TASK"
private const val channelId = "task_reminders"

enum class NotificationAvailability { AVAILABLE, PERMISSION_REQUIRED, BLOCKED }

class TaskNotifications(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    fun availability(): NotificationAvailability {
        createChannel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return NotificationAvailability.PERMISSION_REQUIRED

        if (!manager.areNotificationsEnabled() || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                manager.getNotificationChannel(channelId)?.importance == NotificationManager.IMPORTANCE_NONE)
        ) return NotificationAvailability.BLOCKED

        return NotificationAvailability.AVAILABLE
    }

    fun sendTest(): NotificationAvailability = post(
        tag = "test",
        title = context.getString(R.string.notifications_test_title),
        message = context.getString(R.string.notifications_test_message),
        intent = Intent(context, MainActivity::class.java)
    )

    internal fun sendReminder(task: TaskEntity, key: ReminderKey) {
        val dueDate = task.dueDate ?: return
        val message = context.getString(R.string.task_due_date_summary, formatTaskDate(dueDate))
        val intent = Intent(context, MainActivity::class.java)
            .setAction(openReminderTaskAction)
            .setData(Uri.Builder().scheme("taskplanner").authority("task").appendPath(task.id.toString()).build())
        post("reminder:${key.tag}", task.title, message, intent)
    }

    private fun post(tag: String, title: String, message: String, intent: Intent): NotificationAvailability {
        val status = availability()
        if (status != NotificationAvailability.AVAILABLE) return status

        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val tap = PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(tap)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        return try {
            manager.notify(tag, 0, notification)
            NotificationAvailability.AVAILABLE
        } catch (_: SecurityException) {
            availability().takeIf { it != NotificationAvailability.AVAILABLE } ?: NotificationAvailability.BLOCKED
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId, context.getString(R.string.notifications_channel), NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(channel)
        }
    }
}
