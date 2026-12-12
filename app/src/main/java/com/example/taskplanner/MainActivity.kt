package com.example.taskplanner

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.taskplanner.navigation.TaskPlannerNavHost
import com.example.taskplanner.notifications.openReminderTaskAction
import com.example.taskplanner.ui.theme.TaskPlannerTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val requestedTask = MutableStateFlow<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestedTask.value = if (savedInstanceState == null) {
            reminderTaskId(intent)
        } else {
            savedInstanceState.getLong("pendingReminderTask").takeIf { it > 0 }
        }
        val dependencies = application as TaskPlannerApplication
        setContent {
            val taskId by requestedTask.collectAsStateWithLifecycle()
            TaskPlannerTheme {
                TaskPlannerNavHost(
                    dependencies.taskRepository,
                    dependencies.projectRepository,
                    dependencies.notificationPreferences,
                    dependencies.taskNotifications,
                    requestedTaskId = taskId,
                    onTaskRequestHandled = { id -> requestedTask.compareAndSet(id, null) }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        reminderTaskId(intent)?.let { requestedTask.value = it }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        requestedTask.value?.let { outState.putLong("pendingReminderTask", it) }
    }

    private fun reminderTaskId(intent: Intent): Long? =
        intent.data?.takeIf {
            intent.action == openReminderTaskAction && it.scheme == "taskplanner" && it.authority == "task"
        }?.lastPathSegment?.toLongOrNull()?.takeIf { it > 0 }
}
