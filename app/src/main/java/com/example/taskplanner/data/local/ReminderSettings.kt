package com.example.taskplanner.data.local

import androidx.room.ColumnInfo
import java.time.LocalTime

enum class ReminderOffset(val days: Long, val bit: Int) {
    WEEK(7, 8), THREE_DAYS(3, 4), ONE_DAY(1, 2), DUE_DAY(0, 1)
}

data class ReminderSettings(
    @ColumnInfo(defaultValue = "0") val enabled: Boolean = false,
    @ColumnInfo(defaultValue = "540") val minuteOfDay: Int = 540,
    @ColumnInfo(defaultValue = "1") val offsetsMask: Int = ReminderOffset.DUE_DAY.bit
) {
    val time: LocalTime get() = LocalTime.of(minuteOfDay / 60, minuteOfDay % 60)

    fun includes(offset: ReminderOffset): Boolean = offsetsMask and offset.bit != 0

    fun toggle(offset: ReminderOffset): ReminderSettings = copy(offsetsMask = offsetsMask xor offset.bit)
}
