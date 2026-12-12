package com.example.taskplanner.notifications

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.taskplanner.data.local.ReminderOffset
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReminderAlarmIdentityTest {
    @Test
    fun replacingAndCancellingOneAlarmLeavesOtherOffsetsAndTasksIntact() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val alarms = ReminderAlarms(context)
        val taskId = UUID.randomUUID().mostSignificantBits and (Long.MAX_VALUE - 1)
        val edited = ReminderKey(taskId, ReminderOffset.DUE_DAY)
        val otherOffset = ReminderKey(taskId, ReminderOffset.ONE_DAY)
        val otherTask = ReminderKey(taskId + 1, ReminderOffset.DUE_DAY)
        val keys = listOf(edited, otherOffset, otherTask)
        val start = Instant.now().plus(1, ChronoUnit.DAYS)

        try {
            keys.forEach { alarms.schedule(it, start) }
            val original = requireNotNull(existingAlarm(context, edited))
            val offsetAlarm = requireNotNull(existingAlarm(context, otherOffset))
            val taskAlarm = requireNotNull(existingAlarm(context, otherTask))
            assertNotEquals(original, offsetAlarm)
            assertNotEquals(original, taskAlarm)

            alarms.schedule(edited, start.plus(1, ChronoUnit.HOURS))
            assertEquals(original, existingAlarm(context, edited))

            alarms.cancel(edited)
            assertNull(existingAlarm(context, edited))
            assertEquals(offsetAlarm, existingAlarm(context, otherOffset))
            assertEquals(taskAlarm, existingAlarm(context, otherTask))
        } finally {
            keys.forEach(alarms::cancel)
        }
    }

    private fun existingAlarm(context: Context, key: ReminderKey): PendingIntent? =
        PendingIntent.getBroadcast(
            context, 0,
            Intent(context, ReminderReceiver::class.java)
                .setAction(reminderAlarmAction)
                .setData(Uri.parse("taskplanner://reminder/${key.taskId}/${key.offset.days}")),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
}
