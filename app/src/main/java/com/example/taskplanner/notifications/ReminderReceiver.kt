package com.example.taskplanner.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.taskplanner.TaskPlannerApplication
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val application = context.applicationContext as TaskPlannerApplication
        val result = goAsync()
        application.reminderScope.launch {
            try {
                withTimeout(8_000) {
                    when (intent.action) {
                        reminderAlarmAction -> {
                            val parts = intent.data?.pathSegments.orEmpty()
                            val key = reminderKey(parts.getOrNull(0), parts.getOrNull(1))
                            if (key != null && intent.hasExtra(alarmTimeExtra)) {
                                val time = Instant.ofEpochMilli(intent.getLongExtra(alarmTimeExtra, 0))
                                application.reminderScheduler.deliver(key, time)
                            }
                        }
                        Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
                        Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> {
                            application.reminderScheduler.reconcile(
                                reinstall = true,
                                discardElapsed = true
                            )
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                if (cancelled is kotlinx.coroutines.TimeoutCancellationException) {
                    Log.w("ReminderReceiver", "The reminder broadcast timed out", cancelled)
                } else {
                    throw cancelled
                }
            } catch (error: Exception) {
                Log.w("ReminderReceiver", "Could not process reminder broadcast", error)
            } finally {
                result.finish()
            }
        }
    }
}
