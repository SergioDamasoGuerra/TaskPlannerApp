package com.example.taskplanner.data.local

import androidx.room.TypeConverter
import java.time.LocalDate

class TaskConverters {
    @TypeConverter
    fun dateToEpochDay(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun epochDayToDate(epochDay: Long?): LocalDate? = epochDay?.let(LocalDate::ofEpochDay)

    // Keep these stored codes stable if enum constants are renamed or reordered.
    @TypeConverter
    fun priorityToCode(priority: TaskPriority): Int = when (priority) {
        TaskPriority.LOW -> 0
        TaskPriority.MEDIUM -> 1
        TaskPriority.HIGH -> 2
    }

    @TypeConverter
    fun codeToPriority(code: Int): TaskPriority = when (code) {
        0 -> TaskPriority.LOW
        1 -> TaskPriority.MEDIUM
        2 -> TaskPriority.HIGH
        else -> error("Unknown task priority code: $code")
    }
}
