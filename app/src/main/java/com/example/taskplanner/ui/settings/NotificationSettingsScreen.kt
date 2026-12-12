package com.example.taskplanner.ui.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.taskplanner.R
import com.example.taskplanner.ui.components.ScreenMessage
import com.example.taskplanner.notifications.NotificationAvailability
import com.example.taskplanner.notifications.TaskNotifications

@Composable
fun NotificationSettingsScreen(
    state: NotificationSettingsState,
    notifications: TaskNotifications,
    onToggle: (Boolean) -> Unit
) {
    var feedback by rememberSaveable { mutableStateOf<Int?>(null) }
    var sendAfterPermission by rememberSaveable { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val shouldSend = sendAfterPermission
        sendAfterPermission = false
        feedback = if (!granted) {
            R.string.notifications_permission_required
        } else if (shouldSend) {
            testFeedback(notifications.sendTest())
        } else {
            availabilityFeedback(notifications.availability())
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).toggleable(
                    value = state.enabled == true,
                    enabled = state.enabled != null,
                    role = Role.Switch,
                    onValueChange = { enabled ->
                        onToggle(enabled)
                        feedback = null
                        if (enabled) {
                            val availability = notifications.availability()
                            if (availability == NotificationAvailability.PERMISSION_REQUIRED) {
                                sendAfterPermission = false
                                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                feedback = availabilityFeedback(availability)
                            }
                        }
                    }
                ).padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.notifications_global), modifier = Modifier.weight(1f))
                Switch(
                    checked = state.enabled == true,
                    onCheckedChange = null,
                    enabled = state.enabled != null
                )
            }
        }
        if (state.failed) {
            ScreenMessage(R.string.notifications_settings_error, isError = true)
        }
        OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = {
            if (notifications.availability() == NotificationAvailability.PERMISSION_REQUIRED) {
                sendAfterPermission = true
                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                feedback = testFeedback(notifications.sendTest())
            }
        }) {
            Text(stringResource(R.string.notifications_test))
        }
        feedback?.let { ScreenMessage(it, isError = it != R.string.notifications_test_sent) }
    }
}

private fun availabilityFeedback(status: NotificationAvailability): Int? = when (status) {
    NotificationAvailability.AVAILABLE -> null
    NotificationAvailability.PERMISSION_REQUIRED -> R.string.notifications_permission_required
    NotificationAvailability.BLOCKED -> R.string.notifications_blocked
}

private fun testFeedback(status: NotificationAvailability): Int =
    availabilityFeedback(status) ?: R.string.notifications_test_sent
